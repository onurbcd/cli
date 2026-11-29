# Permissões e backup

Avaliação feita na Fase 3 do `TODO.md`. Nenhum valor secreto é registrado aqui.

## Modos do banco

| Modo | Comando | Dados |
|------|---------|-------|
| Dev (padrão) | `./reset-db.sh` | Sem volume. Cada execução apaga todos os dados. |
| Persistente (prod) | `./reset-db.sh --persist` | Volume `postgres-cli-data`. O container é recriado e os dados ficam. |
| Persistente, do zero | `./reset-db.sh --persist --wipe` | Apaga o volume e recria. Perda total. |

No modo persistente, usuário e senha só valem na criação do volume. Para trocar a senha depois (ver [`security-rotation.md`](security-rotation.md)), use `ALTER USER` dentro do container ou recrie com `--wipe`.

## Permissões

| Recurso | Regra | Aplicação |
|---------|-------|-----------|
| Porta do PostgreSQL | Só em `127.0.0.1`. | `reset-db.sh` publica `127.0.0.1:5432`; antes era `0.0.0.0`, acessível na rede local. |
| Usuário do banco | A aplicação e o Flyway usam o mesmo usuário, que é o superusuário do container. | **Risco aceito**: banco local de usuário único. Separar um papel de runtime sem DDL exigiria duas credenciais; reavaliar se o banco passar a ser compartilhado ou remoto. |
| `CLI_STORAGE_PATH` | Só o dono acessa (`700`). | `AdminPathsValidator` falha na subida se grupo ou outros têm qualquer permissão; ao criar o diretório, usa `700`. Corrija com `chmod 700 "$CLI_STORAGE_PATH"`. |
| `CLI_FILES_PATH` | Somente leitura para a aplicação; não pode ser gravável por grupo ou outros. | Validado na subida (`chmod go-w`). |
| `.env` | `600`. | Ignorado pelo Git. Verifique com `stat -c %a .env`. |
| Backups | `600`, no diretório `backups/` (ignorado pelo Git). | `backup.sh` usa `umask 077`. |

A verificação de permissões só vale em sistemas de arquivos POSIX; em outros ela é ignorada.

## Backup

O estado da aplicação está em três lugares, e os três são necessários para restaurar:

1. **Banco** (`cli`): `./backup.sh` gera `cli-db-<data>.dump` com `pg_dump --format=custom`.
2. **Documentos** (`CLI_STORAGE_PATH`): `./backup.sh` gera `cli-storage-<data>.tar.gz`. Os arquivos ficam fora do banco, então um dump sozinho deixa os documentos órfãos.
3. **Chave** (`CLI_CRYPTO_KEY` no `.env`): **não** vai no backup. Sem ela, os segredos da tabela `secret` não podem ser decifrados. Guarde o `.env` num cofre de senhas ou em mídia cifrada, separado dos dumps.

Estratégia recomendada para o modo persistente:

- Rodar `./backup.sh` antes de cada atualização de versão, antes de qualquer `--wipe` e periodicamente (por exemplo, semanal, via cron).
- Manter ao menos uma cópia fora da máquina, cifrada (os dumps contêm segredos cifrados e dados pessoais).
- Testar a restauração de vez em quando: `docker exec -i postgres-cli pg_restore -U "$CLI_DB_USERNAME" -d cli --clean --if-exists < backups/cli-db-<data>.dump` e `tar -xzf backups/cli-storage-<data>.tar.gz -C "$CLI_STORAGE_PATH"`.
- Retenção e rotação dos arquivos em `backups/` são manuais; não há automação.

No modo dev os dados são descartáveis e o backup é opcional.

## Não verificado

`backup.sh` e as flags novas do `reset-db.sh` passaram em `bash -n`, mas não foram executados contra um container real nesta sessão.
