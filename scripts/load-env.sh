#!/usr/bin/env bash
# Charge les variables du fichier .env dans le shell courant.
# Usage (a la racine du projet) :  source scripts/load-env.sh
set -a
# shellcheck disable=SC1091
source .env
set +a
echo "Variables du fichier .env chargees dans ce shell."
