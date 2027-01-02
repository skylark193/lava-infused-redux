package com.skylark193.lava_infused_redux.command;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.Config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * {@code /lavaconfig} — every mod config option addressable from chat, so players can
 * tune the mod without opening the config screen:
 *
 * <pre>
 * /lavaconfig list                  the sections and how many options each holds
 * /lavaconfig list &lt;section&gt;        every option in a section with its live value
 * /lavaconfig get &lt;option&gt;          value, default, allowed range and help text
 * /lavaconfig set &lt;option&gt; &lt;value&gt;  apply immediately (range-checked, saved, synced)
 * /lavaconfig reset &lt;option&gt;        back to the default
 * </pre>
 *
 * <p>Options are named by their dotted spec path (e.g.
 * {@code batteries.baseBatteryCapacityFe}); root-section options have no prefix. The
 * tree is generated from {@link Config#COMMAND_OPTIONS}, and a gametest pins that the
 * registry covers exactly the spec's leaves — new options become commands for free.
 * Changes apply live (every value is read through {@code .get()} where used), persist
 * to the config file, and are pushed to clients through {@link ConfigChangedPayload}.
 * Requires OP level 2.</p>
 */
public final class ModCommands {
    private ModCommands() {
    }

    /** Registry options grouped by their section (root options live under "general"). */
    private static final Map<String, List<Config.CommandOption<?>>> SECTIONS = buildSections();

    public static void register(final RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lavaconfig")
                .requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("list")
                        .executes(ModCommands::listSections)
                        .then(Commands.argument("section", StringArgumentType.word())
                                .suggests(ModCommands::suggestSections)
                                .executes(ModCommands::listSection)))
                .then(Commands.literal("get")
                        .then(Commands.argument("option", StringArgumentType.word())
                                .suggests(ModCommands::suggestOptions)
                                .executes(ModCommands::getOption)))
                .then(Commands.literal("set")
                        .then(Commands.argument("option", StringArgumentType.word())
                                .suggests(ModCommands::suggestOptions)
                                .then(Commands.argument("value", StringArgumentType.word())
                                        .executes(ModCommands::setOption))))
                .then(Commands.literal("reset")
                        .then(Commands.argument("option", StringArgumentType.word())
                                .suggests(ModCommands::suggestOptions)
                                .executes(ModCommands::resetOption))));
    }

    /** Hook up from the mod constructor alongside the other command/payload wiring. */
    public static void registerPayloads(final RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(ConfigChangedPayload.TYPE, ConfigChangedPayload.STREAM_CODEC,
                        ConfigChangedPayload::handle);
    }

    // ------------------------------------------------------------------ subcommands

    private static int listSections(final CommandContext<CommandSourceStack> ctx) {
        final CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.header"), true);
        for (final Map.Entry<String, List<Config.CommandOption<?>>> section : SECTIONS.entrySet()) {
            source.sendSuccess(() -> Component
                    .literal(section.getKey() + " (" + section.getValue().size() + ")")
                    .withStyle(style -> style.withClickEvent(
                            new ClickEvent.RunCommand("/lavaconfig list " + section.getKey()))), false);
        }
        source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.hint"), false);
        return SECTIONS.size();
    }

    private static int listSection(final CommandContext<CommandSourceStack> ctx) {
        final String section = StringArgumentType.getString(ctx, "section");
        final List<Config.CommandOption<?>> options = SECTIONS.get(section.toLowerCase(Locale.ROOT));
        if (options == null) {
            return unknownSection(ctx.getSource(), section);
        }
        for (final Config.CommandOption<?> option : options) {
            ctx.getSource().sendSuccess(() -> Component
                    .literal("  " + option.path() + " = " + option.value().get())
                    .withStyle(style -> style
                            .withClickEvent(new ClickEvent.RunCommand("/lavaconfig get " + option.path()))
                            .withHoverEvent(new HoverEvent.ShowText(detailText(option)))), false);
        }
        return options.size();
    }

    private static int getOption(final CommandContext<CommandSourceStack> ctx) {
        final Config.CommandOption<?> option = optionOrError(ctx);
        if (option == null) {
            return 0;
        }
        final CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.literal(option.path() + " = " + option.value().get()), false);
        source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.default",
                String.valueOf(option.value().getDefault())), false);
        if (option.min() != null) {
            source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.range",
                    String.valueOf(option.min()), String.valueOf(option.max())), false);
        }
        final String comment = comment(option.path());
        if (!comment.isEmpty()) {
            source.sendSuccess(() -> Component.literal(comment), false);
        }
        source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.usage",
                option.path()), false);
        return 1;
    }

    private static int setOption(final CommandContext<CommandSourceStack> ctx) {
        final Config.CommandOption<?> option = optionOrError(ctx);
        if (option == null) {
            return 0;
        }
        final CommandSourceStack source = ctx.getSource();
        final String raw = StringArgumentType.getString(ctx, "value");
        if (option.min() != null) {
            final long parsed;
            try {
                parsed = Long.parseLong(raw.trim());
            } catch (final NumberFormatException e) {
                source.sendFailure(Component.translatable("lava_infused_redux.command.config.badvalue",
                        raw, option.path()));
                return 0;
            }
            if (parsed < option.min() || parsed > option.max()) {
                source.sendFailure(Component.translatable("lava_infused_redux.command.config.outofrange",
                        option.path(), String.valueOf(option.min()), String.valueOf(option.max())));
                return 0;
            }
        }
        final Object before = option.value().get();
        if (!applyParsedValue(option.value(), raw)) {
            source.sendFailure(Component.translatable("lava_infused_redux.command.config.badvalue",
                    raw, option.path()));
            return 0;
        }
        Config.SPEC.save();
        syncChanged(source.getServer(), option.path(), String.valueOf(option.value().get()));
        source.sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.changed",
                option.path(), String.valueOf(option.value().get()), String.valueOf(before)), true);
        return 1;
    }

    private static int resetOption(final CommandContext<CommandSourceStack> ctx) {
        final Config.CommandOption<?> option = optionOrError(ctx);
        if (option == null) {
            return 0;
        }
        final Object before = option.value().get();
        resetValue(option.value());
        Config.SPEC.save();
        syncChanged(ctx.getSource().getServer(), option.path(), String.valueOf(option.value().get()));
        ctx.getSource().sendSuccess(() -> Component.translatable("lava_infused_redux.command.config.reset",
                option.path(), String.valueOf(option.value().get()), String.valueOf(before)), true);
        return 1;
    }

    // ------------------------------------------------------------------ plumbing

    /** Parse {@code raw} against the concrete value type and set it; false when unparsable. */
    static boolean applyParsedValue(final ModConfigSpec.ConfigValue<?> value, final String raw) {
        if (value instanceof ModConfigSpec.BooleanValue flag) {
            final Boolean parsed = parseBool(raw);
            if (parsed == null) {
                return false;
            }
            flag.set(parsed);
            return true;
        }
        if (value instanceof ModConfigSpec.IntValue number) {
            try {
                number.set(Integer.parseInt(raw.trim()));
                return true;
            } catch (final NumberFormatException e) {
                return false;
            }
        }
        if (value instanceof ModConfigSpec.LongValue longNumber) {
            try {
                longNumber.set(Long.parseLong(raw.trim()));
                return true;
            } catch (final NumberFormatException e) {
                return false;
            }
        }
        if (value instanceof ModConfigSpec.DoubleValue doubleNumber) {
            try {
                doubleNumber.set(Double.parseDouble(raw.trim()));
                return true;
            } catch (final NumberFormatException e) {
                return false;
            }
        }
        return false;
    }

    /** Restore one option to its spec default (capture-friendly wrapper). */
    private static <T> void resetValue(final ModConfigSpec.ConfigValue<T> value) {
        value.set(value.getDefault());
    }

    private static Boolean parseBool(final String raw) {
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "true", "on", "1" -> Boolean.TRUE;
            case "false", "off", "0" -> Boolean.FALSE;
            default -> null;
        };
    }

    /** Push one changed value to every connected client (see {@link ConfigChangedPayload}). */
    private static void syncChanged(final MinecraftServer server, final String path, final String value) {
        final ConfigChangedPayload payload = new ConfigChangedPayload(List.of(path), List.of(value));
        for (final ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send(payload);
        }
    }

    private static Config.CommandOption<?> optionOrError(final CommandContext<CommandSourceStack> ctx) {
        final String path = StringArgumentType.getString(ctx, "option");
        final Config.CommandOption<?> option = Config.findOption(path);
        if (option == null) {
            ctx.getSource().sendFailure(Component.translatable("lava_infused_redux.command.config.unknown",
                    path));
        }
        return option;
    }

    private static int unknownSection(final CommandSourceStack source, final String section) {
        source.sendFailure(Component.translatable("lava_infused_redux.command.config.unknownsection",
                section));
        return 0;
    }

    /** Hover/click text: the spec's own comment plus default/range. */
    private static Component detailText(final Config.CommandOption<?> option) {
        final StringBuilder text = new StringBuilder(comment(option.path()));
        if (!text.isEmpty()) {
            text.append('\n');
        }
        text.append("Default: ").append(option.value().getDefault());
        if (option.min() != null) {
            text.append("  (allowed: ").append(option.min()).append("..").append(option.max()).append(')');
        }
        text.append('\n').append("Click: /lavaconfig get ").append(option.path());
        return Component.literal(text.toString());
    }

    /** The option's help comment as recorded on the spec (multi-line, may be empty). */
    private static String comment(final String path) {
        if (Config.SPEC.getSpec() instanceof CommentedConfig commented) {
            final Object raw = commented.getComment(Arrays.asList(path.split("\\.")));
            return raw instanceof String string ? string : "";
        }
        return "";
    }

    private static Map<String, List<Config.CommandOption<?>>> buildSections() {
        final Map<String, List<Config.CommandOption<?>>> sections = new LinkedHashMap<>();
        for (final Config.CommandOption<?> option : Config.COMMAND_OPTIONS) {
            final int dot = option.path().indexOf('.');
            final String section = dot < 0 ? "general" : option.path().substring(0, dot);
            sections.computeIfAbsent(section, k -> new java.util.ArrayList<>()).add(option);
        }
        return sections;
    }

    private static CompletableFuture<Suggestions> suggestOptions(
            final CommandContext<CommandSourceStack> ctx, final SuggestionsBuilder builder) {
        final String rest = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (final Config.CommandOption<?> option : Config.COMMAND_OPTIONS) {
            if (option.path().toLowerCase(Locale.ROOT).startsWith(rest)) {
                builder.suggest(option.path());
            }
        }
        return builder.buildFuture();
    }

    private static CompletableFuture<Suggestions> suggestSections(
            final CommandContext<CommandSourceStack> ctx, final SuggestionsBuilder builder) {
        final String rest = builder.getRemaining().toLowerCase(Locale.ROOT);
        for (final String section : SECTIONS.keySet()) {
            if (section.startsWith(rest)) {
                builder.suggest(section);
            }
        }
        return builder.buildFuture();
    }
}
