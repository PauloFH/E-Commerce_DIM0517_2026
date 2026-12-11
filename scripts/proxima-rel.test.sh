#!/usr/bin/env bash
# Testa proxima-rel.sh em repositórios temporários.
set -euo pipefail

script="$(cd "$(dirname "$0")" && pwd)/proxima-rel.sh"
falhas=0

# confere(descrição, esperado, origem, tags...)
confere() {
    local descricao=$1 esperado=$2 origem=$3
    shift 3
    local repo obtido
    repo=$(mktemp -d)
    (
        cd "$repo"
        git init -q
        git -c user.name=t -c user.email=t@t commit -q --allow-empty -m inicial
        for tag in "$@"; do git tag "$tag"; done
    )
    obtido=$(cd "$repo" && bash "$script" "$origem" 2>/dev/null || echo "ERRO")
    rm -rf "$repo"
    if [ "$obtido" = "$esperado" ]; then
        echo "ok   $descricao"
    else
        echo "FALHA $descricao: esperado '$esperado', obtido '$obtido'"
        falhas=$((falhas + 1))
    fi
}

confere "sem tags, release"                 rel-1.0.0  release/1.0
confere "sem tags, hotfix"                  rel-1.0.0  hotfix/1.0.1
confere "rel-1.2.2, hotfix"                 rel-1.2.3  hotfix/1.2.3   rel-1.2.2
confere "rel-1.2.2, release"                rel-1.3.0  release/1.3    rel-1.2.2
confere "rel-1.9.0 e rel-1.10.0, release"   rel-1.11.0 release/1.11   rel-1.9.0 rel-1.10.0
confere "rel-1.9.0 e rel-1.10.0, hotfix"    rel-1.10.1 hotfix/1.10.1  rel-1.9.0 rel-1.10.0
confere "ignora tags fora do padrão"        rel-1.3.0  release/1.3    rel-1.2.2 rel-1.99 rel-2.0.0-rc1 rc-1.0.0
confere "rel-1.08.0 lido em base 10, release" rel-1.9.0  release/1.9    rel-1.08.0
confere "rel-1.08.0 lido em base 10, hotfix"  rel-1.8.1  hotfix/1.8.1   rel-1.08.0
confere "feature é erro"                    ERRO       feature/1-x    rel-1.2.2
confere "feature sem tags é erro"           ERRO       feature/1-x

[ "$falhas" -eq 0 ] && echo "Todos os casos passaram" || { echo "$falhas caso(s) com falha"; exit 1; }
