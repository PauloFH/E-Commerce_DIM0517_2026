#!/usr/bin/env bash
# Exercita o script da VPS sem Docker, cluster, rede ou acesso ao ambiente de produção.
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/deploy-producao.sh"
raiz=$(mktemp -d)
trap 'rm -rf -- "$raiz"' EXIT
mkdir "$raiz/bin"

# docker: só o manifesto das imagens e a ponte do Traefik
cat > "$raiz/bin/docker" <<'BASH'
#!/usr/bin/env bash
set -eu
printf 'docker %s\n' "$*" >> comandos
case "$*" in
    'manifest inspect '*)
        # cada imagem tem o próprio manifesto: os cenários quebram só a api ou só o front
        parte=${3#ghcr.io/paulofh/kompraki-}; parte=${parte%%:*}
        if [[ $CENARIO == manifesto-ausente && $parte == api ]]; then exit 1; fi
        amd64='{"platform": {"architecture": "amd64", "os": "linux"}},'
        case "$CENARIO:$parte" in
            sem-amd64:api | front-sem-amd64:front) amd64= ;;
            windows-amd64:api) amd64='{"platform": {"architecture": "amd64", "os": "windows"}},' ;;
        esac
        echo "{\"manifests\": [{\"platform\": {\"architecture\": \"arm64\", \"os\": \"linux\"}}, $amd64"
        echo '{"platform": {"architecture": "unknown", "os": "unknown"}}]}'
        ;;
    'compose -p kompraki-ponte -f ponte/compose.yml up -d') ;;
    *) exit 2 ;;
esac
BASH

# kubectl: guarda a imagem de cada Deployment num arquivo; a etapa diz se é o deploy ou o rollback
cat > "$raiz/bin/kubectl" <<'BASH'
#!/usr/bin/env bash
set -eu
printf 'kubectl %s\n' "$*" >> comandos
case "$*" in
    '-n kompraki get deploy '*) cat "imagem-$5" ;;
    '-n kompraki set image deploy/'*)
        alvo=${5#deploy/}; imagem=${6#*=}
        printf '%s\n' "$imagem" > "imagem-$alvo"
        if [[ $imagem == *:rel-1.0.0 ]]; then echo rollback > etapa; else echo deploy > etapa; fi
        ;;
    '-n kompraki rollout status '*)
        if [[ $CENARIO == rollout-falha && $(cat etapa) == deploy ]]; then exit 1; fi
        ;;
    *) exit 2 ;;
esac
BASH

cat > "$raiz/bin/curl" <<'BASH'
#!/usr/bin/env bash
set -eu
etapa=$(cat etapa 2>/dev/null || echo antes)
# só o HTTPS do domínio de produção conta: outro host ou HTTP não verifica nada
case "${!#}" in
    https://kompraki.com.br/ | https://kompraki.com.br/loja/produto/1/estoque) ;;
    *) printf 000; exit 6 ;;
esac
if [[ $CENARIO == rollback-falha && $etapa == rollback ]]; then
    printf 503
elif [[ ${!#} == */estoque ]]; then
    case "$CENARIO:$etapa" in
        api-falha:deploy | rollback-falha:deploy)
            echo '<html>404 do proxy</html>' > "$5"
            printf 404 ;;
        vazio:deploy)
            echo '{"status":404,"codigoErro":"produto.naoEncontrado"}' > "$5"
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
    local cenario=$1 tag=$2 esperado=$3
    local estado=.deploy/versao-ativa
    mkdir -p "$raiz/$cenario/scripts"
    cp "$script" "$raiz/$cenario/scripts/"
    cd "$raiz/$cenario"
    touch comandos
    mkdir .deploy
    printf 'rel-1.0.0\n' > "$estado"
    printf 'ghcr.io/paulofh/kompraki-api:rel-1.0.0\n' > imagem-api
    printf 'ghcr.io/paulofh/kompraki-front:rel-1.0.0\n' > imagem-front

    local resultado=0
    CENARIO=$cenario SSH_ORIGINAL_COMMAND=$tag KOMPRAKI_KUBECONFIG=/dev/null bash scripts/deploy-producao.sh > saida 2>&1 || resultado=$?
    if [[ $resultado != "$esperado" ]]; then
        cat saida
        printf 'FALHA %s: saída esperada %s, obtida %s\n' "$cenario" "$esperado" "$resultado" >&2
        exit 1
    fi

    if [[ $esperado == 0 ]]; then
        grep -Fx -- "$tag" "$estado" > /dev/null
        grep -Fq "Deploy verificado: $tag" saida
        grep -Fx -- "ghcr.io/paulofh/kompraki-api:$tag" imagem-api > /dev/null
        grep -Fx -- "ghcr.io/paulofh/kompraki-front:$tag" imagem-front > /dev/null
        grep -Fxq 'docker compose -p kompraki-ponte -f ponte/compose.yml up -d' comandos
    else
        # a versão registrada e as imagens no cluster continuam as anteriores
        grep -Fx -- 'rel-1.0.0' "$estado" > /dev/null
        if [[ $cenario != rollback-falha ]]; then
            grep -Fx -- 'ghcr.io/paulofh/kompraki-api:rel-1.0.0' imagem-api > /dev/null
            grep -Fx -- 'ghcr.io/paulofh/kompraki-front:rel-1.0.0' imagem-front > /dev/null
        fi
    fi

    case $cenario in
        invalida) [[ ! -s comandos ]] ;;
        manifesto-ausente | sem-amd64 | windows-amd64)
            # recusado antes de tocar no cluster ou na ponte
            ! grep -q 'kubectl\|compose' comandos
            grep -Fq 'kompraki-api:rel-1.0.1' saida ;;
        front-sem-amd64)
            # a api passou e o front, conferido também, barrou o deploy
            grep -Fq 'manifest inspect ghcr.io/paulofh/kompraki-front:rel-1.0.1' comandos
            ! grep -q 'kubectl\|compose' comandos
            grep -Fq 'kompraki-front:rel-1.0.1' saida ;;
        api-falha | rollout-falha)
            grep -Fq 'set image deploy/api api=ghcr.io/paulofh/kompraki-api:rel-1.0.0' comandos
            grep -Fq 'set image deploy/front front=ghcr.io/paulofh/kompraki-front:rel-1.0.0' comandos
            grep -Fq 'Rollback verificado: ghcr.io/paulofh/kompraki-api:rel-1.0.0' saida ;;
        rollback-falha) grep -Fq 'A recuperação falhou' saida ;;
    esac
    printf 'ok   %s\n' "$cenario"
)

confere invalida 'rel-1.0.1; outro-comando' 1
confere manifesto-ausente rel-1.0.1 1
confere sem-amd64 rel-1.0.1 1
confere front-sem-amd64 rel-1.0.1 1
confere windows-amd64 rel-1.0.1 1
confere saudavel rel-1.0.1 0
confere vazio rel-1.0.1 0
confere api-falha rel-1.0.1 1
confere rollout-falha rel-1.0.1 1
confere rollback-falha rel-1.0.1 1
