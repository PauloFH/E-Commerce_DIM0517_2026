#!/usr/bin/env bash
# Recebe uma tag pelo comando SSH forçado e atualiza a api e o front no cluster k3s.
# O banco é o PostgreSQL compartilhado do cluster (banco/pg): o deploy não mexe nele.
set -euo pipefail
umask 077

tag=${SSH_ORIGINAL_COMMAND:-}
formato_tag='^rel-[0-9]+\.[0-9]+\.[0-9]+$'
if [[ ! $tag =~ $formato_tag ]]; then
    echo 'Informe uma única tag no formato rel-X.Y.Z.' >&2
    exit 1
fi

cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.."
# conta kompraki-deploy (k8s/deploy-rbac.yaml): só troca as imagens da api e do front
export KUBECONFIG=${KOMPRAKI_KUBECONFIG:-$HOME/.kube/kompraki-deploy.yaml}
k() { kubectl -n kompraki "$@"; }
imagem() { printf 'ghcr.io/paulofh/kompraki-%s:%s' "$1" "$2"; }

mkdir -p .deploy
exec 9>.deploy/lock
flock -n 9

temporario=$(mktemp -d .deploy/tentativa.XXXXXX)
atualizacao_iniciada=false

# Antes de mexer em qualquer coisa: as duas imagens da tag precisam rodar na VM pequena (amd64).
for parte in api front; do
    if ! manifesto=$(docker manifest inspect "$(imagem "$parte" "$tag")"); then
        echo "A imagem $(imagem "$parte" "$tag") não foi encontrada." >&2
        exit 1
    fi
    if ! jq -e 'any(.manifests[]?; .platform.os == "linux" and .platform.architecture == "amd64")' <<< "$manifesto" > /dev/null; then
        echo "A imagem $(imagem "$parte" "$tag") não tem a versão linux/amd64 que o cluster usa." >&2
        exit 1
    fi
done

# A ponte entre o Traefik (Docker) e o front no cluster; sem mudança, não reinicia nada.
docker compose -p kompraki-ponte -f ponte/compose.yml up -d

api_anterior=$(k get deploy api -o jsonpath='{.spec.template.spec.containers[0].image}')
front_anterior=$(k get deploy front -o jsonpath='{.spec.template.spec.containers[0].image}')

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

aplicar() {
    k set image deploy/api "api=$1" &&
    k set image deploy/front "front=$2" &&
    k rollout status deploy/api --timeout=300s &&
    k rollout status deploy/front --timeout=180s
}

restaurar() {
    if aplicar "$api_anterior" "$front_anterior" && verificar; then
        echo "Rollback verificado: $api_anterior $front_anterior" >&2
    else
        return 1
    fi
}

finalizar() {
    local resultado=$?
    if (( resultado != 0 )) && $atualizacao_iniciada; then
        if ! restaurar; then
            echo 'A recuperação falhou. Confira os pods com kubectl -n kompraki get pods.' >&2
        fi
    fi
    rm -rf -- "$temporario"
}

trap finalizar EXIT
trap 'exit 1' HUP INT TERM

atualizacao_iniciada=true
aplicar "$(imagem api "$tag")" "$(imagem front "$tag")"
verificar
printf '%s\n' "$tag" > .deploy/versao-ativa
atualizacao_iniciada=false
echo "Deploy verificado: $tag"
