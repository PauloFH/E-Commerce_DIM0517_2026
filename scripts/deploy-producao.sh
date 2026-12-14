#!/usr/bin/env bash
# Recebe uma tag pelo comando SSH forçado e preserva o volume do PostgreSQL.
set -euo pipefail
umask 077

tag=${SSH_ORIGINAL_COMMAND:-}
formato_tag='^rel-[0-9]+\.[0-9]+\.[0-9]+$'
formato_imagem='^sha256:[a-f0-9]{64}$'
if [[ ! $tag =~ $formato_tag ]]; then
    echo 'Informe uma única tag no formato rel-X.Y.Z.' >&2
    exit 1
fi

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
compose=(docker compose -f compose.producao.yml)
export TAG=$tag

mkdir -p .deploy
exec 9>.deploy/lock
flock -n 9

estado=.deploy/versao-ativa
anterior=
if [[ -e $estado ]]; then
    read -r anterior api_anterior front_anterior extra < "$estado"
    if [[ ! $anterior =~ $formato_tag || ! $api_anterior =~ $formato_imagem ||
          ! $front_anterior =~ $formato_imagem || -n $extra ]]; then
        echo 'O registro da última versão saudável é inválido.' >&2
        exit 1
    fi
else
    containers=$("${compose[@]}" ps -aq api front)
    if [[ -n $containers ]]; then
        echo 'Já existem containers da aplicação sem registro de versão. Confira a instalação antes de prosseguir.' >&2
        exit 1
    fi
fi

temporario=$(mktemp -d .deploy/tentativa.XXXXXX)
atualizacao_iniciada=false

# Verifica por HTTPS o front e uma consulta somente leitura que passa pelo Nuxt até o banco.
verificar() {
    local pagina codigo
    local url=https://kompraki.com.br
    for _ in {1..20}; do
        if pagina=$(curl -sS --max-time 3 -o /dev/null -w '%{http_code}' "$url/") &&
           [[ $pagina == 200 ]] &&
           codigo=$(curl -sS --max-time 3 -o "$temporario/estoque.json" -w '%{http_code}' "$url/loja/produto/1/estoque") &&
           jq -e --arg codigo "$codigo" '
               ($codigo == "200" and .codigo == 1 and (.estoque | type) == "number") or
               ($codigo == "404" and .status == 404 and (.codigoErro | type) == "string")
           ' "$temporario/estoque.json" > /dev/null; then
            return 0
        fi
        sleep 2
    done
    echo 'O front ou a consulta de estoque falhou na verificação HTTPS.' >&2
    return 1
}

# Usa os IDs das imagens verificadas, inclusive quando a tag atual foi republicada.
restaurar() {
    if [[ -z $anterior ]]; then
        echo 'Primeiro deploy sem versão anterior. Removendo os containers da aplicação.' >&2
        "${compose[@]}" rm -sf api front
    elif docker image tag "$api_anterior" "ghcr.io/paulofh/kompraki-api:$anterior" &&
         docker image tag "$front_anterior" "ghcr.io/paulofh/kompraki-front:$anterior" &&
         TAG=$anterior "${compose[@]}" up -d --wait --wait-timeout 120 --pull never api front &&
         verificar; then
        echo "Rollback verificado: $anterior" >&2
    else
        return 1
    fi
}

finalizar() {
    local resultado=$?
    if (( resultado != 0 )) && $atualizacao_iniciada; then
        if ! restaurar; then
            echo 'A recuperação falhou. Confira os containers e o registro da última versão saudável.' >&2
        fi
    fi
    rm -rf -- "$temporario"
}

trap finalizar EXIT
trap 'exit 1' HUP INT TERM

"${compose[@]}" pull api front
api=$(docker image inspect --format '{{.Id}}' "ghcr.io/paulofh/kompraki-api:$tag")
front=$(docker image inspect --format '{{.Id}}' "ghcr.io/paulofh/kompraki-front:$tag")
printf '%s %s %s\n' "$tag" "$api" "$front" > "$temporario/versao-ativa"

atualizacao_iniciada=true
"${compose[@]}" up -d --wait --wait-timeout 120 api front
verificar
mv -f -- "$temporario/versao-ativa" "$estado"
atualizacao_iniciada=false
echo "Deploy verificado: $tag"
