package com.victoriamangles.genesis;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.victoriamangles.genesis.core.GeneticsEnums.RemoveReason;
import com.victoriamangles.genesis.core.PathogenState;
import com.victoriamangles.genesis.gene.GeneManager;
import com.victoriamangles.genesis.pathogen.PathogenManager;
import com.victoriamangles.genesis.pathogen.ThermometerItem;
import com.victoriamangles.genesis.player.GenesisPlayerData;
import com.victoriamangles.genesis.player.PlayerDataEvents;
import com.victoriamangles.genesislib.IPathogen;
import com.victoriamangles.genesislib.GenesisRegistries;
import com.victoriamangles.genesislib.IGene;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Admin- und Testbefehl /genesis (Berechtigungsstufe 2).
 * <pre>
 * /genesis registry                       Anzahl Gene und Erreger
 * /genesis status [spieler]               Temperatur, Impfschutz, Erreger mit Stufe
 * /genesis temp &lt;spieler&gt; &lt;°C&gt;           Körpertemperatur setzen
 * /genesis pathogen infect|cure &lt;spieler&gt; &lt;erreger&gt;
 * /genesis pathogen stage &lt;spieler&gt; &lt;stufe&gt; &lt;erreger&gt;   (0 = Inkubation)
 * /genesis gene list [spieler]            aktive Gene
 * /genesis gene add &lt;spieler&gt; &lt;gen&gt;      Gen injizieren (gleiche Regeln wie die Plasmid-Spritze)
 * /genesis gene remove &lt;spieler&gt; &lt;gen&gt;   Gen entfernen (Grund ADMIN)
 * /genesis gene clear &lt;spieler&gt;          alle Gene entfernen
 * </pre>
 */
public final class GenesisCommand {

    private GenesisCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("genesis").requires(s -> s.hasPermission(2))
                .then(Commands.literal("registry").executes(GenesisCommand::registry))
                .then(Commands.literal("status")
                        .executes(c -> status(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(c -> status(c, EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("temp").then(Commands.argument("player", EntityArgument.player())
                        .then(Commands.argument("celsius", FloatArgumentType.floatArg(30f, 47f)).executes(GenesisCommand::temp))))
                .then(Commands.literal("pathogen")
                        .then(Commands.literal("infect").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("pathogen", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.PATHOGENS.ids(), b))
                                        .executes(GenesisCommand::infect))))
                        .then(Commands.literal("cure").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("pathogen", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.PATHOGENS.ids(), b))
                                        .executes(GenesisCommand::cure))))
                        .then(Commands.literal("strain").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("contagion", FloatArgumentType.floatArg(0.25f, 3f))
                                        .then(Commands.argument("speed", FloatArgumentType.floatArg(0.25f, 3f))
                                                .then(Commands.argument("severity", FloatArgumentType.floatArg(0.25f, 3f))
                                                        .then(Commands.argument("pathogen", StringArgumentType.greedyString())
                                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.PATHOGENS.ids(), b))
                                                                .executes(GenesisCommand::strain)))))))
                        .then(Commands.literal("stage").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("stage", IntegerArgumentType.integer(0, 10))
                                        .then(Commands.argument("pathogen", StringArgumentType.greedyString())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.PATHOGENS.ids(), b))
                                                .executes(GenesisCommand::stage))))))
                .then(Commands.literal("gene")
                        .then(Commands.literal("list")
                                .executes(c -> list(c, c.getSource().getPlayerOrException()))
                                .then(Commands.argument("player", EntityArgument.player())
                                        .executes(c -> list(c, EntityArgument.getPlayer(c, "player")))))
                        .then(Commands.literal("add").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("gene", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.GENES.ids(), b))
                                        .executes(GenesisCommand::add))))
                        .then(Commands.literal("remove").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("gene", StringArgumentType.greedyString())
                                        .suggests((c, b) -> SharedSuggestionProvider.suggest(GenesisRegistries.GENES.ids(), b))
                                        .executes(GenesisCommand::remove))))
                        .then(Commands.literal("clear").then(Commands.argument("player", EntityArgument.player())
                                .executes(GenesisCommand::clear)))));
    }

    private static int registry(CommandContext<CommandSourceStack> c) {
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.registry",
                GenesisRegistries.GENES.size(), GenesisRegistries.PATHOGENS.size()), false);
        return 1;
    }

    private static int list(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        List<IGene> genes = GeneManager.genes(p);
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.list",
                p.getDisplayName(), genes.size(), GenesisConfig.GENE_LIMIT.get()), false);
        for (IGene g : genes) c.getSource().sendSuccess(() -> Component.literal(" - ").append(g.getDisplayName())
                .append(Component.literal(" (" + g.getId() + ")")), false);
        return genes.size();
    }

    private static int add(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IGene g = gene(c);
        if (g == null) return 0;
        GeneManager.Result r = GeneManager.apply(p, g);
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", r.name()), true);
        return r == GeneManager.Result.SUCCESS ? 1 : 0;
    }

    private static int remove(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IGene g = gene(c);
        if (g == null) return 0;
        boolean ok = GeneManager.remove(p, g.getId().toString(), RemoveReason.ADMIN);
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", ok ? "REMOVED" : "NOT_ACTIVE"), true);
        return ok ? 1 : 0;
    }

    private static int clear(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        int n = GeneManager.clear(EntityArgument.getPlayer(c, "player"), RemoveReason.ADMIN);
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", "REMOVED " + n), true);
        return n;
    }

    private static int status(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        GenesisPlayerData d = PlayerDataEvents.get(p);
        if (d == null) return 0;
        long now = p.level().getGameTime();
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.status", p.getDisplayName(),
                ThermometerItem.reading(p), d.vaccineExpiry > now ? (d.vaccineExpiry - now) / 1200 : 0), false);
        d.activePathogens.forEach((id, tag) -> {
            PathogenState s = PathogenManager.read(tag);
            String line = s.stage == 0 ? " - " + id + ": Inkubation/incubation " + s.incubation / 20 + " s"
                    : " - " + id + ": Stufe/stage " + s.stage + " (" + s.timer / 20 + " s)" + (s.expired ? " [abgelaufen/expired]" : "");
            String strain = com.victoriamangles.genesis.pathogen.Strains.describe(com.victoriamangles.genesis.pathogen.Strains.read(tag));
            c.getSource().sendSuccess(() -> Component.literal(line + strain), false);
        });
        return d.activePathogens.size();
    }

    private static int temp(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        GenesisPlayerData d = PlayerDataEvents.get(p);
        if (d == null) return 0;
        d.bodyTemperature = FloatArgumentType.getFloat(c, "celsius");
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.thermometer", p.getDisplayName(), ThermometerItem.reading(p)), true);
        return 1;
    }

    private static int infect(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IPathogen path = pathogen(c);
        if (path == null) return 0;
        boolean ok = PathogenManager.infect(p, path, c.getSource().getEntity());
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", ok ? "INFECTED" : "ALREADY_OR_CANCELLED"), true);
        return ok ? 1 : 0;
    }

    private static int cure(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IPathogen path = pathogen(c);
        if (path == null) return 0;
        boolean ok = PathogenManager.cure(p, path.getId().toString());
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", ok ? "CURED" : "NOT_INFECTED"), true);
        return ok ? 1 : 0;
    }

    private static int stage(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IPathogen path = pathogen(c);
        if (path == null) return 0;
        PathogenManager.setStage(p, path, IntegerArgumentType.getInteger(c, "stage"));
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", "STAGE " + PathogenManager.stage(p, path.getId().toString())), true);
        return 1;
    }

    private static int strain(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "player");
        IPathogen path = pathogen(c);
        GenesisPlayerData d = PlayerDataEvents.get(p);
        if (path == null || d == null) return 0;
        net.minecraft.nbt.CompoundTag tag = d.activePathogens.get(path.getId().toString());
        if (tag == null) {
            c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result", "NOT_INFECTED"), false);
            return 0;
        }
        com.victoriamangles.genesis.core.Strain s = new com.victoriamangles.genesis.core.Strain(
                FloatArgumentType.getFloat(c, "contagion"), FloatArgumentType.getFloat(c, "speed"),
                FloatArgumentType.getFloat(c, "severity"), com.victoriamangles.genesis.pathogen.Strains.read(tag).generation() + 1);
        com.victoriamangles.genesis.pathogen.Strains.write(tag, s);
        c.getSource().sendSuccess(() -> Component.translatable("message.genesis.cmd.result",
                "STRAIN" + com.victoriamangles.genesis.pathogen.Strains.describe(s)), true);
        return 1;
    }

    private static IPathogen pathogen(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "pathogen").trim();
        IPathogen p = GenesisRegistries.pathogen(id);
        if (p == null) c.getSource().sendFailure(Component.translatable("message.genesis.cmd.unknown_pathogen", id));
        return p;
    }

    private static IGene gene(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "gene").trim();
        IGene g = GenesisRegistries.gene(id);
        if (g == null) c.getSource().sendFailure(Component.translatable("message.genesis.cmd.unknown_gene", id));
        return g;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Admin-/Testbefehl /genesis für Gene und Registries (1.20.1)
 */
