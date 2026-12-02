# Clans Konoha Addon — base integrada 1.1.0

Addon para Minecraft 1.20.1 / Forge 47.2.0 / Java 17, destinado ao Narutoto 0.4.1.

## O que foi confirmado nas fontes fornecidas

A análise de `fontes_narutoto.zip` confirmou:

- `narutoto:uchiha_npc_1`, `narutoto:uchiha_npc_2` e `narutoto:uchiha_npc_3` no registro `NarutotoModEntities`.
- `narutoto:hyuga_npc` no mesmo registro.
- Não foram encontrados registros de entidades Nara ou Uzumaki no registro de entidades examinado.
- Os advancements `narutoto:uchiha_clan`, `narutoto:uzumaki_clan`, `narutoto:nara_clan` e `narutoto:hyuga_clan`.
- `ReturnClanProcedure` lê as variáveis `if_show_uzumaki`, `if_show_uchiha`, `if_show_hyuga` e `if_show_nara` da Capability `NarutotoModVariables.PLAYER_VARIABLES_CAPABILITY`.
- A geração original de Konoha é Jigsaw. O pool `narutoto:konoha_village_house` é chamado pelos conectores das estradas originais.

## Implementado nesta versão

### Casas temáticas integradas ao Jigsaw original

Foram criados quatro templates NBT próprios:

- `clanskonoha:uchiha_clan_house`
- `clanskonoha:uzumaki_clan_house`
- `clanskonoha:nara_clan_house`
- `clanskonoha:hyuga_clan_house`

Cada casa tem dimensões 13×10×13, telhado em camadas, varanda, portas, janelas, iluminação e decoração/interior próprios. Cada template inclui dez NPCs persistentes identificados por `ForgeData` com:

- `clanskonoha_clan`
- `clanskonoha_generated`

Uchiha e Hyuga usam os tipos de entidade confirmados do Narutoto. Nara e Uzumaki usam aldeões vanilla identificados pelo addon, pois as fontes examinadas não registram entidades próprias desses clãs.

O recurso `data/narutoto/worldgen/template_pool/konoha_village_house.json` preserva os elementos originais do pool e acrescenta os quatro templates do addon. Assim, as estradas Jigsaw originais podem selecionar as casas novas durante a geração natural de Konoha.

**Importante:** a seleção de peças do pool é probabilística. Esta versão adiciona casas temáticas ao tecido da Konoha original, mas ainda não garante quatro bairros geograficamente separados nem uma quantidade fixa de 25–40 NPCs por clã. A quantidade depende do número de conectores de casa gerados pela estrutura original.

### Missões

Comandos mantidos:

- `/missao`
- `/missão`
- `/clanskonoha status`
- `/clanskonoha ajuda`

A missão escolhe um objetivo aleatório de 25 a 40 NPCs, não permite iniciar outra missão enquanto houver uma ativa, conta somente entidades com as duas tags do addon, atualiza o progresso a cada cinco eliminações e concede 250 pontos de experiência ao concluir.

A identificação do clã consulta primeiro a Capability real do Narutoto 0.4.1 por reflexão, sem exigir o JAR do mod como dependência de compilação. Os advancements confirmados são usados apenas como fallback.

## Limitações e segurança

- Worldgen novo só afeta chunks que ainda não foram gerados. O addon não tenta reescrever chunks existentes nem remover construções de jogadores.
- O override do pool original preserva os elementos do JSON fornecido, mas outro datapack/mod que também substitua `narutoto:konoha_village_house` poderá entrar em conflito.
- Os quatro distritos separados, com portões próprios e 25–40 NPCs garantidos por clã, ainda exigem uma etapa adicional de composição Jigsaw com pools direcionais e peças de entrada específicas. Não foi implementado um gerador aleatório em torno do jogador.
- As casas e NPCs novos ainda precisam ser validados visualmente em um mundo de teste com Narutoto 0.4.1.

## Compilação pelo GitHub Actions

1. Envie o conteúdo deste projeto para um repositório GitHub.
2. Abra **Actions**.
3. Execute **Build Clans Konoha Addon** por `Run workflow`, ou faça push para `main`/`master`.
4. Abra a execução concluída.
5. Baixe o artifact `clans-konoha-addon-<commit>`.

O workflow usa Java 17, Gradle 8.8 e executa `gradle clean build`. O JAR é publicado como Artifact.

## Instalação no Minecraft

Coloque o JAR gerado em `mods/` junto com Forge 1.20.1, Narutoto 0.4.1 e suas dependências normais.

Faça backup do mundo antes de testar. Para conferir as casas novas, gere chunks ainda não explorados em uma região onde a estrutura original de Konoha possa aparecer.
