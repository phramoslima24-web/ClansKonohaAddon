# Narutoto — Clãs de Konoha (addon)

Addon Forge para **Minecraft 1.20.1 / Forge 47.x**, feito para trabalhar com **Narutoto 0.4.1**.

## O que está implementado

- `/missao` e `/missão`: missão de eliminar entre **25 e 40 NPCs do próprio clã**.
- Progresso persistente no NBT do jogador; contagem somente de NPCs marcados pelo addon.
- `/clanskonoha gerar`: cria quatro distritos em quatro direções ao redor da posição do jogador, com ruas, cercas, casas temáticas e 32 NPCs por distrito (128 no total).
- `/clanskonoha status` e `/clanskonoha ajuda`.
- Uchiha usa as entidades existentes `narutoto:uchiha_npc_1/2/3`; Hyuga usa `narutoto:hyuga_npc`.
- O material-fonte entregue não contém entidades Nara ou Uzumaki. Para não inventar IDs que não existem, esses dois distritos usam aldeões do Minecraft identificados como membros do clã. Eles continuam contando para as missões deste addon.

## Instalação

1. Instale Minecraft 1.20.1, Forge 47.x e Narutoto 0.4.1 com as dependências que o Narutoto exigir.
2. Baixe o JAR gerado pelo workflow do GitHub Actions.
3. Coloque `clans-konoha-addon-1.0.0.jar` em `.minecraft/mods` junto do Narutoto.
4. Entre em um mundo e faça backup antes de gerar os bairros.
5. Vá até o centro da área onde quer expandir Konoha e execute `/clanskonoha gerar` uma única vez.
6. Jogadores que já escolheram um dos quatro clãs no Narutoto podem digitar `/missão`.

## Compilar pelo GitHub Actions

Envie esta pasta para um repositório GitHub. O workflow `.github/workflows/build.yml` compila com Java 17 e Gradle 8.8. Em **Actions**, execute `Build Clans Konoha Addon`; o JAR ficará nos Artifacts.

## Limitações conhecidas desta versão

- O ZIP de fontes fornecido é um despejo de fontes/recursos, não um projeto Gradle completo: não veio com `gradlew`, `build.gradle` nem configuração de workspace. Este addon é um projeto Forge independente.
- O comando `/clanskonoha gerar` usa a posição atual como centro e constrói os distritos ao redor dela. Ele não consegue detectar automaticamente os limites da Konoha original do Narutoto.
- Os distritos são construções simples geradas por blocos, não as estruturas NBT originais do mod.
- Os NPCs Nara/Uzumaki usam aldeões porque não há classes/IDs de entidades desses clãs no código-fonte recebido. Uma futura versão pode trocar por NPCs próprios quando houver modelos/entidades correspondentes.
- Os NPCs Uchiha e Hyuga mantêm o comportamento que já existe no Narutoto. A missão não altera IA, técnicas ou relações diplomáticas internas dessas entidades.
