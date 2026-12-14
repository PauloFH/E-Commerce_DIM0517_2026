#!/usr/bin/env bash
# Exercita o script da VPS sem Docker, rede ou acesso ao ambiente de produção.
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/deploy-producao.sh"
raiz=$(mktemp -d)
trap 'rm -rf -- "$raiz"' EXIT
mkdir "$raiz/bin"

export ID_API_ANTERIOR ID_FRONT_ANTERIOR ID_API ID_FRONT
printf -v ID_API_ANTERIOR 'sha256:%064d' 1
printf -v ID_FRONT_ANTERIOR 'sha256:%064d' 2
printf -v ID_API 'sha256:%064d' 3
printf -v ID_FRONT 'sha256:%064d' 4

cat > "$raiz/bin/docker" <<'BASH'
#!/usr/bin/env bash
set -eu
printf '%s %s\n' "$TAG" "$*" >> comandos
case "$*" in
    'compose -f compose.producao.yml ps -aq api front')
        if [[ $CENARIO == preexistente ]]; then echo container; fi
        ;;
    'compose -f compose.producao.yml pull api front')
        if [[ $CENARIO == pull ]]; then exit 1; fi
        ;;
    'compose -f compose.producao.yml up -d --wait --wait-timeout 120 api front')
        echo deploy > etapa
        if [[ $CENARIO == parcial ]]; then exit 1; fi
        ;;
    'compose -f compose.producao.yml up -d --wait --wait-timeout 120 --pull never api front')
        echo rollback > etapa
        ;;
    'compose -f compose.producao.yml rm -sf api front' | 'image tag '*)
        ;;
    'image inspect '*kompraki-api:*) echo "$ID_API" ;;
    'image inspect '*kompraki-front:*) echo "$ID_FRONT" ;;
    *) exit 2 ;;
esac
BASH

cat > "$raiz/bin/curl" <<'BASH'
#!/usr/bin/env bash
set -eu
etapa=$(cat etapa)
if [[ $CENARIO == rollback-falha && $etapa == rollback ]]; then
    printf 503
elif [[ ${!#} == */estoque ]]; then
    case "$CENARIO:$etapa" in
        primeiro:deploy)
            echo '{"status":404,"codigoErro":"produto.naoEncontrado"}' > "$5"
            printf 404 ;;
        api-falha:deploy | rollback-falha:deploy | mesma-tag:deploy | primeiro-falha:deploy)
            echo '<html>404 do proxy</html>' > "$5"
            printf 404 ;;
        *)
            echo '{"codigo":1,"estoque":2}' > "$5"
            printf 200 ;;
    esac
else
    printf 200
fi
BASH

printf '#!/usr/bin/env bash\nexit 0\n' > "$raiz/bin/sleep"
chmod +x "$raiz/bin/"*
export PATH="$raiz/bin:$PATH"

confere() (
    local cenario=$1 tag=$2 inicial=$3 esperado=$4
    local estado=.deploy/versao-ativa
    mkdir -p "$raiz/$cenario/scripts"
    cp "$script" "$raiz/$cenario/scripts/"
    cd "$raiz/$cenario"
    touch comandos
    if [[ $inicial == ativa ]]; then
        mkdir .deploy
        printf 'rel-1.0.0 %s %s\n' "$ID_API_ANTERIOR" "$ID_FRONT_ANTERIOR" > "$estado"
    fi

    local resultado=0
    CENARIO=$cenario SSH_ORIGINAL_COMMAND=$tag bash scripts/deploy-producao.sh > saida 2>&1 || resultado=$?
    if [[ $resultado != "$esperado" ]]; then
        cat saida
        printf 'FALHA %s: saída esperada %s, obtida %s\n' "$cenario" "$esperado" "$resultado" >&2
        exit 1
    fi

    if [[ $esperado == 0 ]]; then
        grep -Fx -- "$tag $ID_API $ID_FRONT" "$estado" > /dev/null
        grep -Fq "Deploy verificado: $tag" saida
    elif [[ $inicial == ativa ]]; then
        grep -Fx -- "rel-1.0.0 $ID_API_ANTERIOR $ID_FRONT_ANTERIOR" "$estado" > /dev/null
    else
        [[ ! -e $estado ]]
    fi

    case $cenario in
        invalida) [[ ! -s comandos ]] ;;
        preexistente) grep -Fq 'Já existem containers' saida ;;
        pull)
            [[ $(wc -l < comandos) == 1 ]]
            grep -Fq 'pull api front' comandos ;;
        parcial | api-falha | mesma-tag)
            grep -Fq "image tag $ID_API_ANTERIOR ghcr.io/paulofh/kompraki-api:rel-1.0.0" comandos
            grep -Fq "image tag $ID_FRONT_ANTERIOR ghcr.io/paulofh/kompraki-front:rel-1.0.0" comandos
            grep -Fq 'Rollback verificado: rel-1.0.0' saida ;;
        rollback-falha) grep -Fq 'A recuperação falhou' saida ;;
        primeiro-falha)
            grep -Fq 'compose -f compose.producao.yml rm -sf api front' comandos ;;
    esac
    printf 'ok   %s\n' "$cenario"
)

confere invalida 'rel-1.0.1; outro-comando' vazio 1
confere preexistente rel-1.0.1 vazio 1
confere pull rel-1.0.1 ativa 1
confere primeiro rel-1.0.0 vazio 0
confere saudavel rel-1.0.1 ativa 0
confere parcial rel-1.0.1 ativa 1
confere api-falha rel-1.0.1 ativa 1
confere mesma-tag rel-1.0.0 ativa 1
confere rollback-falha rel-1.0.1 ativa 1
confere primeiro-falha rel-1.0.0 vazio 1
