package br.com.pedro.clanskonoha;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;
import java.util.Random;

public final class ClanSystems {
    private static final String NPC_CLAN = "clanskonoha_clan";
    private static final String NPC_GENERATED = "clanskonoha_generated";
    private static final String MISSION = "clanskonoha_mission";
    private static final String GOAL = "clanskonoha_goal";
    private static final String COUNT = "clanskonoha_count";
    private static final String[] CLANS = {"uchiha", "uzumaki", "nara", "hyuga"};
    private static final Random RANDOM = new Random();

    @SubscribeEvent
    public void registerCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("missao").executes(ctx -> startMission(ctx.getSource())));
        dispatcher.register(Commands.literal("missão").executes(ctx -> startMission(ctx.getSource())));
        dispatcher.register(Commands.literal("clanskonoha")
            .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
            .then(Commands.literal("ajuda").executes(ctx -> help(ctx.getSource()))));
    }

    private int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(
            "Clans Konoha: /missao ou /missão inicia uma missão; " +
            "/clanskonoha status mostra o progresso; /clanskonoha ajuda mostra esta mensagem. " +
            "As casas temáticas entram na geração Jigsaw original de Konoha em chunks novos."
        ).withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private int startMission(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            source.sendFailure(Component.literal("Este comando só pode ser usado por um jogador."));
            return 0;
        }

        String clan = readNarutotoClan(player);
        if (clan == null) {
            player.sendSystemMessage(Component.literal(
                "Não foi possível identificar seu clã na Capability do Narutoto. Escolha um clã no mod e tente novamente."
            ).withStyle(ChatFormatting.RED));
            return 0;
        }

        if (player.getPersistentData().getInt(GOAL) > 0) {
            player.sendSystemMessage(Component.literal(
                "Você já possui uma missão ativa. Use /clanskonoha status."
            ).withStyle(ChatFormatting.YELLOW));
            return 1;
        }

        int goal = 25 + RANDOM.nextInt(16);
        player.getPersistentData().putString(MISSION, clan);
        player.getPersistentData().putInt(GOAL, goal);
        player.getPersistentData().putInt(COUNT, 0);

        player.sendSystemMessage(Component.literal("NOVA MISSÃO — DESAFIO DO CLÃ").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal(
            "Objetivo: derrotar " + goal + " NPCs identificados do clã " + title(clan) + "."
        ).withStyle(ChatFormatting.RED));
        player.sendSystemMessage(Component.literal("Progresso: 0/" + goal).withStyle(ChatFormatting.GRAY));
        return 1;
    }

    private int status(CommandSourceStack source) {
        if (!(source.getEntity() instanceof ServerPlayer player)) return 0;
        int goal = player.getPersistentData().getInt(GOAL);
        if (goal <= 0) {
            player.sendSystemMessage(Component.literal("Você não possui uma missão ativa. Use /missao.").withStyle(ChatFormatting.GRAY));
            return 1;
        }

        int count = player.getPersistentData().getInt(COUNT);
        String clan = player.getPersistentData().getString(MISSION);
        player.sendSystemMessage(Component.literal(
            "Missão do clã " + title(clan) + ": " + count + "/" + goal
        ).withStyle(ChatFormatting.GOLD));
        return 1;
    }

    @SubscribeEvent
    public void onNpcDeath(LivingDeathEvent event) {
        Entity victim = event.getEntity();
        if (!victim.getPersistentData().getBoolean(NPC_GENERATED)) return;

        String victimClan = victim.getPersistentData().getString(NPC_CLAN);
        if (victimClan.isBlank()) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;

        var data = killer.getPersistentData();
        if (data.getInt(GOAL) <= 0 || !victimClan.equals(data.getString(MISSION))) return;

        int count = data.getInt(COUNT) + 1;
        int goal = data.getInt(GOAL);
        data.putInt(COUNT, count);

        if (count >= goal) {
            data.putInt(GOAL, 0);
            data.putInt(COUNT, 0);
            data.putString(MISSION, "");
            killer.sendSystemMessage(Component.literal(
                "DESAFIO CONCLUÍDO! Você completou a missão do clã " + title(victimClan) + "."
            ).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            killer.giveExperiencePoints(250);
        } else if (count % 5 == 0) {
            killer.sendSystemMessage(Component.literal(
                "Progresso da missão: " + count + "/" + goal
            ).withStyle(ChatFormatting.GOLD));
        }
    }

    /**
     * Narutoto 0.4.1 guarda a escolha do clã em PlayerVariables da
     * Capability PLAYER_VARIABLES_CAPABILITY. A reflexão evita exigir
     * o JAR do Narutoto como dependência de compilação do addon.
     */
    private String readNarutotoClan(ServerPlayer player) {
        try {
            Class<?> variablesClass = Class.forName("net.mcreator.narutoto.network.NarutotoModVariables");
            Field capabilityField = variablesClass.getField("PLAYER_VARIABLES_CAPABILITY");
            Capability<?> capability = (Capability<?>) capabilityField.get(null);

            @SuppressWarnings({"rawtypes", "unchecked"})
            LazyOptional<?> optional = player.getCapability((Capability) capability, null);

            Object variables = optional.resolve().orElse(null);
            if (variables != null) {
                // Ordem igual à ReturnClanProcedure original do Narutoto 0.4.1.
                String[] order = {"uzumaki", "uchiha", "hyuga", "nara"};
                for (String clan : order) {
                    Field flag = variables.getClass().getField("if_show_" + clan);
                    if (flag.getBoolean(variables)) return clan;
                }
                return null;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Fallback abaixo para builds/versões em que a Capability não esteja acessível.
        }

        for (String clan : CLANS) {
            Advancement advancement = player.getServer().getAdvancements()
                .getAdvancement(new ResourceLocation("narutoto", clan + "_clan"));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                return clan;
            }
        }
        return null;
    }

    private String title(String clan) {
        if (clan == null || clan.isBlank()) return "Desconhecido";
        return Character.toUpperCase(clan.charAt(0)) + clan.substring(1);
    }
}
