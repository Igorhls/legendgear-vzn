# LegendGear VZN

Port não oficial do LegendGear 1 e 2, de NMcCoy, para **NeoForge 1.21.1** (Java 21), com conteúdo novo.

*In English: an unofficial NeoForge 1.21.1 port of NMcCoy's LegendGear, with new content. Features are listed in
[curseforge/description.md](curseforge/description.md) and changes in [CHANGELOG.md](CHANGELOG.md).*

![Estrela cadente](docs/falling-star.png)

## O que tem no mod

- **Estrelas:** caem à noite perto de quem está a céu aberto. Rendem poeira, pedaços e pedra estelar, com versões infundidas.
- **Prêmios:** fragmentos de esmeralda e corações caem de monstros e do mato.
- **Bombas:** bolsa de bombas, flor-bomba, flechas com bomba (agache ao atirar).
- **Ferramentas:** bumerangues, gancho retrátil, aljava, espelho mágico, bracelete do titã, asas de Ícaro, estrepes, pó mágico, flauta de junco.
- **Medalhões e amuletos** de terra, vento e fogo. Um medalhão carregado também encanta uma espada.
- **Blocos:** arbusto místico, jarro de barro, pedestal de espada, tocha estelar (trilhos), feixe celeste, cadeados e chaves, altar estelar, azurita.
- **Magia do LegendGear 2:** orbes, cajados, vidro estelar, aço estelar e catalisador dimensional.
- **Doces:** cubo de açúcar, pirulitos e chocolate ao leite.

No criativo, use a poeira estelar em um bloco para chamar uma estrela.

## Santuários

![Ruína de um santuário](docs/sanctum-ruin.png)

Masmorras subterrâneas. Na superfície há uma ruína com um feixe de luz que se vê de longe; a escada desce até o salão.

| Sala | O que fazer | O que rende |
| --- | --- | --- |
| Arena | Vencer os monstros do gerador | Chave de ferro |
| Arsenal (cadeado de ferro) | Abrir o baú | Gancho e bombas |
| Abismo | Atravessar com o gancho | Chave de diamante |
| Sala secreta | Achar a parede frágil e explodir uma bomba encostada nela | Medalhão ou amuleto |
| Cofre | Vencer o guardião | Chave de ouro |

As duas jaulas do cofre são inquebráveis: a de ouro guarda o tesouro e a de diamante guarda a Lâmina do Santuário.
Os geradores voltam a dar a chave depois de 30 minutos, então perder uma chave de ferro ou de ouro não tranca a masmorra.

Para achar uma: `/locate structure legendgear:sanctum`. A raridade fica em `data/legendgear/worldgen/structure_set/sanctums.json`
e os tesouros em `data/legendgear/loot_table/sanctum`; um datapack pode trocar os dois.

## Campo Estelar

![Campo Estelar](docs/star-field.png)

Bioma de campos verde-azulados com crateras, areia estrelada e muitos arbustos místicos. À noite, as estrelas caem cerca de três
vezes mais rápido. Ele toma o lugar de parte das planícies e **precisa do TerraBlender** para nascer.

Para achar um: `/locate biome legendgear:star_field`. Outros biomas podem ganhar mais estrelas pela tag `legendgear:frequent_starfall`.

## Corações e vigor

Vença o Guardião de um santuário para ganhar uma **Luz do Santuário** por jogador, e escolha o que fazer com ela:

| Item | Receita, em qualquer ordem | Efeito permanente |
| --- | --- | --- |
| Recipiente de Coração | Luz, pedaço de estrela, fatia de melancia reluzente | Mais um coração, até 10 |
| Recipiente de Vigor | Luz, pedaço de estrela, cenoura dourada | Mais um quinto de roda, até 10 |

As asas de Ícaro gastam vigor: aperte o pulo no ar para bater as asas e segure para planar. O ar quente sobre fogueiras,
fogo, lava e magma faz você subir.

![Planando com as asas de Ícaro](docs/glide.png)

Com `sprintingUsesStamina` ligado, correr também gasta.

## Roda de equipamentos

![Roda de equipamentos](docs/gear-wheel.png)

| Tecla | O que faz |
| --- | --- |
| R (segurar e soltar) | Escolhe a flecha da aljava, ou o item rápido: bomba ou medalhão carregado |
| B | Arremessa o item rápido |

A aljava guarda até 8 tipos de flecha. As teclas podem ser trocadas em Opções > Controles.

## Configurações

Em Mods > LegendGear VZN > Config, ou nos arquivos `legendgear-server.toml` (por mundo) e `legendgear-client.toml`:

| Opção | Para quê |
| --- | --- |
| `heartDropRate`, `emeraldDropRate` | Multiplicam os corações e as esmeraldas (0 desliga, 2 dobra) |
| `starChargeCost`, `starFieldChargeRate` | Tempo entre estrelas e velocidade no Campo Estelar |
| `enableQuiver` | Em `legendgear-startup.toml`: desligue se outro mod já traz uma aljava |
| `maxHeartContainers`, `maxStaminaVessels` | Quantos recipientes cada jogador pode usar |
| `glideStaminaCost` | Vigor gasto por tick ao planar |
| `sprintingUsesStamina` | Ligue para que correr canse |
| `prismaticXp` | Desligue para voltar à textura normal da experiência |

## Compatibilidade

Curios, JEI, Jade e TerraBlender são opcionais: o mod funciona sem eles.

| Slot do Curios | Itens |
| --- | --- |
| Colar | Amuletos |
| Costas | Aljava, asas de Ícaro |
| Cinto | Bolsa de bombas |
| Bracelete | Bracelete do titã |
| Amuleto (charm) | Pena de fênix |

Os itens usados nesses slots aparecem no corpo do personagem.

O JEI mostra as receitas, a infusão, as trocas do pó mágico e a descrição dos itens.

O Jade mostra a chave que cada cadeado pede, a espada do pedestal, o estágio dos arbustos e das flores-bomba e o que você guardou
nos jarros. Os jarros das masmorras continuam sendo surpresa.

Outros mods e datapacks podem mudar as trocas do pó mágico (`data_maps/block/magic_powder.json`), o que as bombas quebram,
onde o gancho prende e onde os arbustos nascem (tags em `data/legendgear/tags`).

## Comandos

| Comando | Para quê |
| --- | --- |
| `./gradlew runClient` | Abrir o jogo com o mod, o Curios, o JEI, o Jade e o TerraBlender |
| `./gradlew runGameTestServer` | Rodar os testes dentro do jogo |
| `./gradlew build` | Gerar o jar em `build/libs` |

## Roteiro

1. ~~Portar o LegendGear 1 e 2 para a 1.21.1~~
2. ~~Masmorras com cadeados e chaves~~
3. ~~Bioma Campo Estelar e equipamentos visíveis~~
4. ~~Roda de equipamentos e aljava com vários tipos de flecha~~
5. ~~Recipientes de coração e vigor~~
6. ~~Planador e correntes de ar quente~~
7. Ajustar o balanceamento jogando
8. Identidade própria: texturas e itens novos
9. Migração para 26.1.2

## Licença

CC BY-NC-SA 4.0, a mesma do original. Veja [CREDITS.md](CREDITS.md).
