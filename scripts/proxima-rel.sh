#!/usr/bin/env bash
# Uso: proxima-rel.sh <origem>   imprime a próxima tag rel-X.Y.Z
#      proxima-rel.sh --anterior imprime a maior tag rel atual (vazio se não houver)
set -euo pipefail

if [ $# -ne 1 ]; then
    echo "uso: $0 <release/*|hotfix/*|--anterior>" >&2
    exit 2
fi

# só aceita tags com três números; sort numérico sobre X.Y.Z, sem o prefixo
anterior=$(git tag -l 'rel-*' | grep -E '^rel-[0-9]+\.[0-9]+\.[0-9]+$' \
    | sort -t. -k1.5,1n -k2,2n -k3,3n | tail -n 1 || true)

if [ "$1" = "--anterior" ]; then
    echo "$anterior"
    exit 0
fi

if [ -z "$anterior" ]; then
    case "$1" in
        release/* | hotfix/*) echo "rel-1.0.0"; exit 0 ;;
    esac
fi

IFS=. read -r x y z <<< "${anterior#rel-}"
case "$1" in
    release/*) echo "rel-$((10#$x)).$((10#$y + 1)).0" ;;
    hotfix/*) echo "rel-$((10#$x)).$((10#$y)).$((10#$z + 1))" ;;
    *)
        echo "origem inválida: $1 (só release/* e hotfix/* geram tag rel)" >&2
        exit 1
        ;;
esac
