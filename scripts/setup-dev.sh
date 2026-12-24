#!/usr/bin/env bash
# Prepara o ambiente local: gera as chaves JWT em keys/ e completa o .env.
# Pode rodar quantas vezes quiser: nunca sobrescreve chaves ou valores existentes.
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")/.."
umask 077

# A pasta fica 700 no host; os arquivos ficam 644 porque o usuário do container precisa lê-los.
mkdir -p keys
if [[ ! -s keys/private.pem ]]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out keys/private.pem 2>/dev/null \
    || { echo "Erro ao gerar a chave. Confira se o OpenSSL está instalado." >&2; exit 1; }
  rm -f keys/public.pem
  echo "Chaves JWT geradas em keys/"
fi
[[ -s keys/public.pem ]] || openssl pkey -in keys/private.pem -pubout -out keys/public.pem
chmod 644 keys/private.pem keys/public.pem

touch .env
chmod 600 .env
if [[ -s .env && -n "$(tail -c1 .env)" ]]; then echo >> .env; fi

# Grava a variável só se ela ainda não tiver valor no .env.
add_if_missing() {
  if ! grep -qE "^$1=.+" .env; then
    printf '%s=%s\n' "$1" "$2" >> .env
    echo "Adicionado ao .env: $1"
  fi
}

add_if_missing POSTGRES_USER "${POSTGRES_USER:-postgres}"
add_if_missing POSTGRES_PASSWORD "${POSTGRES_PASSWORD:-$(openssl rand -hex 16)}"
add_if_missing RABBITMQ_USER "${RABBITMQ_USER:-stockvision}"
add_if_missing RABBITMQ_PASSWORD "${RABBITMQ_PASSWORD:-$(openssl rand -hex 16)}"
add_if_missing INTERNAL_API_TOKEN "$(openssl rand -hex 32)"
add_if_missing JWT_KEYS_DIR "$PWD/keys"

echo "Ambiente pronto."
