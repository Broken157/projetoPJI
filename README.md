# projetoPJI

## Demonstração de candidaturas

O [estudo de caso RF06](docs/estudo-candidatura/README.md) descreve a integração da candidata homologada em laboratório. A [visualização interativa](https://broken157.github.io/demonstracoes-projetos/palco/) usa dados fictícios.

## Configuração segura do backend

Antes de iniciar o backend, configure `DB_PASSWORD` e `JWT_SECRET` no ambiente local ou no gerenciador de segredos do ambiente de execução. `JWT_SECRET` deve ter pelo menos 32 bytes UTF-8 e ser gerado aleatoriamente. Defina também `DB_URL` e `DB_USER` quando os valores locais padrão não se aplicarem.

Não coloque segredos em arquivos versionados, exemplos, logs ou mensagens. Ao implantar esta correção, substitua os valores antigos usados em qualquer ambiente por credenciais novas e armazenadas fora do repositório.
