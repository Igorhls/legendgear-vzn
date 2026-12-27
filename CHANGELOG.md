# Changelog

## 1.0.0 for Minecraft 1.21.1 (NeoForge)

The first full release.

- **New art:** every item, block and piece of worn gear was repainted in the style of current Minecraft, with stronger shading and colored outlines.
- **Legacy art:** the original look is still included. Turn on *LegendGear Legacy Art* in Options > Resource Packs.
- Chained blocks, locks, azurite ore, starry sand, filigreed obsidian and the star altar now use the game's own planks, stone, sand and obsidian, so they match your resource pack.
- Staves are smaller in first person and no longer leave the screen.

### Em português

A primeira versão completa.

- **Arte nova:** todos os itens, blocos e equipamentos do corpo foram repintados no estilo do Minecraft atual, com sombras mais fortes e contornos coloridos.
- **Arte legada:** o visual original continua incluído. Ative *Arte Legada do LegendGear* em Opções > Pacotes de Recursos.
- Blocos acorrentados, cadeados, minério de azurita, areia estelar, obsidiana filigranada e altar estelar agora usam a madeira, a pedra, a areia e a obsidiana do próprio jogo e combinam com o seu pacote de texturas.
- Os cajados ficaram menores em primeira pessoa e não saem mais da tela.

## 0.7.3 for Minecraft 1.21.1 (NeoForge)

- Fixed: the Hobbled effect, from caltrops and ice magic, had no icon.
- Fixed: the magic mirror looked like a stack of squashed mirrors while in use. It is now animated.

### Em português

- Corrigido: o efeito Mancando, das estrepes e da magia de gelo, não tinha ícone.
- Corrigido: o espelho mágico parecia uma pilha de espelhos espremidos durante o uso. Agora ele é animado.

## 0.7.2 for Minecraft 1.21.1 (NeoForge)

- Fixed: a sword taken from a sword pedestal still appeared on it. It was only an image, so no sword was duplicated.

### Em português

- Corrigido: a espada retirada do pedestal continuava aparecendo nele. Era só a imagem, nenhuma espada era duplicada.

## 0.7.1 for Minecraft 1.21.1 (NeoForge)

- Fixed: dedicated servers kicked players with "Flying is not enabled on this server" after about 4 seconds in the air with Icarus wings.
- Tested on a dedicated server, with and without the optional mods.

### Em português

- Corrigido: servidores dedicados expulsavam o jogador com "Flying is not enabled on this server" depois de uns 4 segundos no ar com as asas de Ícaro.
- Testado em servidor dedicado, com e sem os mods opcionais.

## 0.7.0 for Minecraft 1.21.1 (NeoForge)

- **Gliding:** hold the jump key in midair to sail on Icarus wings. It uses up stamina: about 10 seconds with one wheel, 30 with three. Fall damage does not build up while gliding.
- An ordinary jump never opens the wings. Press jump again in midair, or hold it during a fall of more than 3 blocks.
- **Hot air:** gliding above a campfire, fire, lava or magma lifts you, up to 12 blocks high.
- Wings lose 1 durability per second of gliding.
- **Setting:** `glideStaminaCost`. Packs can change what makes hot air with the `legendgear:updrafts` block tag.

### Em português

- **Planador:** segure o pulo no ar para planar com as asas de Ícaro. Gasta vigor: cerca de 10 segundos com uma roda, 30 com três. O dano de queda não acumula enquanto você plana.
- Um pulo comum nunca abre as asas. Aperte o pulo de novo no ar, ou segure durante uma queda de mais de 3 blocos.
- **Ar quente:** planar sobre fogueira, fogo, lava ou magma faz você subir, até 12 blocos de altura.
- As asas perdem 1 de durabilidade por segundo de voo.
- **Configuração:** `glideStaminaCost`. Modpacks podem mudar o que gera ar quente pela tag de blocos `legendgear:updrafts`.

## 0.6.0 for Minecraft 1.21.1 (NeoForge)

- **Sanctum Light:** the sanctum guardian now leaves one to every player who took part, together with the gold key. The challenge can be repeated after 30 minutes, and sanctums that already exist give it too.
- **Heart Container:** a light, a star piece and a glistering melon slice. Adds one heart for good, up to 10.
- **Stamina Vessel:** a light, a star piece and a golden carrot. Adds a fifth of a stamina wheel for good, up to 10.
- **Stamina:** Icarus wings now use up stamina instead of a fixed 3 flaps per jump. A full wheel is still 3 flaps, and three wheels are 9. It returns in about 3 seconds once you land. The wheel beside the crosshair only shows while it is not full.
- **Settings:** `maxHeartContainers`, `maxStaminaVessels` and `sprintingUsesStamina`. The last one is off by default and makes running tiring as well.
- Extra hearts and stamina are kept after death.
- All players and the server need the same version of the mod.

### Em português

- **Luz do Santuário:** o Guardião agora deixa uma para cada jogador que participou, junto com a chave de ouro. O desafio pode ser repetido depois de 30 minutos, e os santuários que já existem também dão a Luz.
- **Recipiente de Coração:** uma Luz, um pedaço de estrela e uma fatia de melancia reluzente. Dá um coração para sempre, até 10.
- **Recipiente de Vigor:** uma Luz, um pedaço de estrela e uma cenoura dourada. Dá um quinto de roda de vigor para sempre, até 10.
- **Vigor:** as asas de Ícaro agora gastam vigor, em vez de terem 3 batidas fixas por salto. Uma roda cheia continua dando 3 batidas, e três rodas dão 9. O vigor volta em cerca de 3 segundos depois do pouso. A roda ao lado da mira só aparece quando não está cheia.
- **Configurações:** `maxHeartContainers`, `maxStaminaVessels` e `sprintingUsesStamina`. A última vem desligada e faz correr também cansar.
- Os corações e o vigor extras continuam depois da morte.
- Todos os jogadores e o servidor precisam da mesma versão do mod.

## 0.5.0 for Minecraft 1.21.1 (NeoForge)

- **Gear wheel:** hold R, point and let go to choose an arrow, bombs or a charged medallion. Tap R to keep the wheel open and click instead. You can keep moving while it is open.
- **New quiver:** holds up to 8 kinds of arrow, tipped and spectral ones included, sharing its 200 spaces. The bow shoots the kind you chose. When it runs out, plain arrows come next.
- **Next arrow:** with a bow or crossbow in hand, the arrow that comes next is shown beside the hotbar.
- **Quick item:** the B key now throws whatever you chose on the wheel, bombs or a medallion. If you had changed this key, set it again.
- **Setting:** `enableQuiver` in `legendgear-startup.toml` removes our quiver from recipes and loot, for packs that already have one.
- Changed: the quiver now comes before special arrows lying loose in the inventory. Arrows in the other hand still come first.
- Quivers from 0.4.0 keep their arrows.

### Em português

- **Roda de equipamentos:** segure R, aponte e solte para escolher uma flecha, bombas ou um medalhão carregado. Um toque em R deixa a roda aberta para escolher com clique. Dá para andar com ela aberta.
- **Aljava nova:** guarda até 8 tipos de flecha, incluindo as de poção e as espectrais, nos mesmos 200 espaços. O arco atira o tipo escolhido. Quando ele acaba, a próxima é a flecha comum.
- **Próxima flecha:** com arco ou besta na mão, ela aparece ao lado da barra de itens.
- **Item rápido:** a tecla B agora arremessa o que você escolheu na roda, bomba ou medalhão. Se você tinha trocado essa tecla, configure de novo.
- **Configuração:** `enableQuiver`, em `legendgear-startup.toml`, tira nossa aljava das receitas e dos prêmios, para modpacks que já têm uma.
- Mudou: a aljava agora vem antes das flechas especiais soltas no inventário. As flechas na outra mão continuam vindo primeiro.
- As aljavas da 0.4.0 mantêm suas flechas.

## 0.4.0 for Minecraft 1.21.1 (NeoForge)

LegendGear VZN is an **unofficial port** of LegendGear and LegendGear 2 by NMcCoy, with new content on top.

### Ported from LegendGear 1 and 2
- **Falling stars** at night, with stardust, star pieces, starstone and their infused forms.
- **Emerald shards and recovery hearts** from monsters, and shards from grass.
- **Bombs**, bomb bag, bomb flowers and bomb arrows (sneak while shooting).
- **Gear:** magic and starsteel boomerangs, hookshot, quiver, magic mirror, titan band, Icarus wings, caltrops, magic powder, reed pipes, slime sword, phoenix feather.
- **Medallions and amulets** of earth, wind and fire. A charged medallion can also be built into a sword.
- **Magic:** orbs, staves, starglass, starsteel and the dimensional catalyst.
- **Blocks:** mystic shrubs, clay jars, sword pedestals, starbeam torches with star rails, skybeams, locks and keys, star altar, azurite ore.
- **Sweets:** sugar cubes, rock candy and milk chocolate.

### New
- **Sanctums:** underground dungeons below a ruin that shines a beam into the sky. Win keys in the arena, cross the chasm with the hookshot, find the hidden room and face the Sanctum Guardian. In multiplayer, the arena and the guardian hand out one key per player taking part.
- **Star Field biome:** teal meadows with craters, starry sand and many mystic shrubs, where stars fall about three times as often. Needs TerraBlender.
- **Worn gear is visible:** amulets, quiver, bomb bag, titan band, phoenix feather and Icarus wings show on the player when worn in Curios slots.
- **Settings** for how often hearts and emeralds drop, how fast stars fall, bomb damage, container sizes and the rainbow experience orbs.

### Optional mods
| Mod | What it adds |
| --- | --- |
| Curios | Slots for amulets, quiver, wings, bomb bag, titan band and phoenix feather |
| JEI | Recipes, infusion, magic powder swaps and item descriptions |
| Jade | Which key a lock needs, the sword on a pedestal, plant growth, what you stored in jars |
| TerraBlender | Generates the Star Field biome |

### Good to know
- Not ported yet: ender medallion, valor headband, whirlwind boots, capture egg, magic ice and boost block.
- Bombs have no crafting recipe, as in the original. Look for bomb flowers near lava.
- New structures, plants and biomes only appear in newly generated chunks. Back up existing worlds first.
- Rarely, the game got stuck on "Saving world" when quitting right after a long teleport, while terrain was still generating. The cause is not known yet. If you see it, please report it with your log.

### License
CC BY-NC-SA 4.0, like the original. Credit to NMcCoy for LegendGear.

---

## 0.4.0 para Minecraft 1.21.1 (NeoForge), em português

O LegendGear VZN é um **port não oficial** do LegendGear e do LegendGear 2, de NMcCoy, com conteúdo novo.

### Portado do LegendGear 1 e 2
- **Estrelas cadentes** à noite, com poeira, pedaços e pedra estelar, e as versões infundidas.
- **Fragmentos de esmeralda e corações** de monstros, e fragmentos do mato.
- **Bombas**, bolsa de bombas, flor-bomba e flechas com bomba (agache ao atirar).
- **Ferramentas:** bumerangues, gancho retrátil, aljava, espelho mágico, bracelete do titã, asas de Ícaro, estrepes, pó mágico, flauta de junco, espada de slime, pena de fênix.
- **Medalhões e amuletos** de terra, vento e fogo. Um medalhão carregado também pode ser embutido numa espada.
- **Magia:** orbes, cajados, vidro estelar, aço estelar e catalisador dimensional.
- **Blocos:** arbusto místico, jarro de barro, pedestal de espada, tocha estelar com trilhos, feixe celeste, cadeados e chaves, altar estelar, azurita.
- **Doces:** cubo de açúcar, pirulitos e chocolate ao leite.

### Novidades
- **Santuários:** masmorras subterrâneas sob uma ruína que lança um feixe de luz ao céu. Ganhe chaves na arena, atravesse o abismo com o gancho, ache a sala secreta e enfrente o Guardião. No multiplayer, a arena e o Guardião dão uma chave para cada jogador que participa.
- **Bioma Campo Estelar:** campos verde-azulados com crateras, areia estrelada e muitos arbustos místicos, onde as estrelas caem cerca de três vezes mais. Precisa do TerraBlender.
- **Equipamentos visíveis:** amuletos, aljava, bolsa de bombas, bracelete, pena de fênix e asas aparecem no personagem quando usados nos slots do Curios.
- **Configurações** para a frequência de corações, esmeraldas e estrelas, dano da bomba, capacidade das bolsas e orbes de experiência coloridos.

### Bom saber
- Ainda não portados: medalhão do ender, faixa do valor, botas do vento, ovo de captura, gelo mágico e bloco de impulso.
- A bomba não tem receita, como no original. Procure flores-bomba perto de lava.
- Estruturas, plantas e biomas novos só aparecem em terreno novo. Faça backup de mundos existentes.
- Raramente, o jogo travou em "Salvando mundo" ao sair logo após um teleporte longo, com terreno ainda sendo gerado. A causa ainda não é conhecida. Se acontecer, relate com o log.
