# Palco | Da confirmação de candidatura ao histórico

> **Escopo e versão:** este estudo descreve o pacote ZIP da versão candidata FE-03.3, executado localmente. O backend não foi implantado nem utilizado em ambiente externo. O fluxo abaixo registra evidência daquela versão e não foi revalidado contra o estado atual de `main`.

O Palco liga artistas e contratantes por meio de vagas. Neste estudo, uma artista quer se candidatar a uma vaga, retirar a candidatura se mudar de ideia e consultar as tentativas anteriores. O RF06 permite uma recandidatura após a retirada e exige preservar o histórico.

**Minha contribuição no projeto:** elaboração de requisitos funcionais e trabalho no backend e na integração do Palco com a equipe. Este recorte mostra como uma regra de produto chega à API, ao banco e à interface.

## Da tela ao PostgreSQL

1. No detalhe da vaga, o frontend React obtém o estado da vaga e o contexto da candidatura. A confirmação explícita aciona `POST /api/candidaturas` com o ID da vaga e a confirmação.
2. O serviço Spring valida o papel do usuário, a elegibilidade e o prazo. Na mesma transação, serializa operações do par artista–vaga, consulta o histórico e registra uma tentativa ativa quando as regras permitem.
3. A retirada muda a tentativa para **Retirada**. A interface relê os dados da API para mostrar as ações disponíveis e permite consultar todas as tentativas em **Minhas candidaturas**.

![Modal do Palco pedindo confirmação para uma vaga fictícia do Festival Cultural Aurora](confirmacao.png)

## Um teste de integração

No laboratório da versão candidata FE-03.3, uma artista confirmou a candidatura e recebeu **HTTP 201**. Em seguida, retirou a primeira tentativa e realizou uma recandidatura, também com **201** e outro identificador. Depois de retirar a segunda, uma terceira confirmação recebeu **409**. A consulta ao PostgreSQL e o histórico mostraram duas tentativas, ambas **Retiradas**. Esse teste verifica a regra de negócio desde a interface até a persistência.

![Tela Minhas candidaturas do Palco com dois registros retirados relativos à vaga fictícia](historico.png)

As capturas usam contas e vaga fictícias. A integração descrita foi executada localmente no pacote ZIP FE-03.3; não houve implantação externa. A revisão da candidata FE-03.3 registrou 19 testes locais do frontend, incluindo o cenário que habilita a recandidatura e bloqueia a terceira tentativa. Esse resultado pertence àquela versão e não foi repetido nesta alteração.

[Simular a regra de candidatura no navegador](https://broken157.github.io/demonstracoes-projetos/palco/).
