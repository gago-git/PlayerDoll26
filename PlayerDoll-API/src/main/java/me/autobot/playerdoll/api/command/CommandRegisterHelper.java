package me.autobot.playerdoll.api.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import me.autobot.playerdoll.api.PlayerDollAPI;
import me.autobot.playerdoll.api.ReflectionUtil;
import me.autobot.playerdoll.api.constant.AbsServerBranch;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.SimpleCommandMap;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

public final class CommandRegisterHelper {
    private static final CommandDispatcher<Object> brigadierDispatcher;
    private static final Object vanillaCommandDispatcherInstance;
    private static final Constructor<?> vanillaCommandWrapperConstructor;
    private static final SimpleCommandMap simpleCommandMap;

    // Minecraft 26.4+ SerializableArgument adaptation (null on 26.1-26.3)
    private static final Class<?> serializableBrigadierWrapperClass;
    private static final Method nmsIntegerArgMethod;
    private static final Method nmsLongArgMethod;
    private static final Method nmsFloatArgMethod;
    private static final Method nmsDoubleArgMethod;
    private static final Method nmsBoolArgMethod;
    private static final Method nmsStringWordMethod;
    private static final Method nmsStringQuotedMethod;
    private static final Method nmsStringGreedyMethod;

    // Minecraft 26.4+ Spigot ParseBox / SuggestionBox sync (Paper uses UpstreamRootNode automatically)
    private static final Field commandsSuggestionBoxField;
    private static final Field commandsParseBoxField;
    private static final Method suggestionBoxFromFullTreeMethod;
    private static final Method parseBoxFromFullTreeMethod;
    private static final java.util.function.Predicate<Object> permissionProviderAlwaysPass;
    private static final Class<?> customSuggestionInterface;
    private static final Class<?> customSuggestionWrapperClass;
    private static final Constructor<?> customSuggestionWrapperConstructor;
    private static final Object askServerInstance;

    private static final Map<CommandNode<Object>, CommandNode<Object>> ADAPTED_NODES = new IdentityHashMap<>();

    static {
        Class<?> nmsCommandsClass = ReflectionUtil.firstClass(
                "net.minecraft.commands.Commands",
                "net.minecraft.commands.CommandDispatcher"
        );
        Object minecraftServerInstance = ReflectionUtil.getDedicatedServerInstance();

        Method commandsMethod = Arrays.stream(minecraftServerInstance.getClass().getMethods())
                .filter(method -> method.getReturnType() == nmsCommandsClass)
                .findFirst()
                .orElseThrow();
        commandsMethod.setAccessible(true);
        vanillaCommandDispatcherInstance = ReflectionUtil.invokeMethod(commandsMethod, minecraftServerInstance);

        Field commandDispatcherField = Arrays.stream(vanillaCommandDispatcherInstance.getClass().getDeclaredFields())
                .filter(field -> field.getType() == CommandDispatcher.class)
                .findFirst()
                .orElseThrow();
        commandDispatcherField.setAccessible(true);

        brigadierDispatcher = (CommandDispatcher<Object>) ReflectionUtil.getField(commandDispatcherField, vanillaCommandDispatcherInstance);

        vanillaCommandWrapperConstructor = ReflectionUtil.getCBClass("command.VanillaCommandWrapper").getDeclaredConstructors()[0];
        try {
            Server server = Bukkit.getServer();
            Field craftCommandMapField = server.getClass().getDeclaredField("commandMap");
            craftCommandMapField.setAccessible(true);
            simpleCommandMap = (SimpleCommandMap) craftCommandMapField.get(server);
        } catch (IllegalAccessException | NoSuchFieldException e) {
            throw new RuntimeException(e);
        }

        // Detect Minecraft 26.4+ SerializableArgument$BrigadierWrapper
        serializableBrigadierWrapperClass = ReflectionUtil.getClass("net.minecraft.commands.arguments.SerializableArgument$BrigadierWrapper");
        if (serializableBrigadierWrapperClass != null) {
            nmsIntegerArgMethod = resolveStatic("net.minecraft.commands.arguments.IntegerArgument", "integer", int.class, int.class);
            nmsLongArgMethod = resolveStatic("net.minecraft.commands.arguments.LongArgument", "longArg", long.class, long.class);
            nmsFloatArgMethod = resolveStatic("net.minecraft.commands.arguments.FloatArgument", "floatArg", float.class, float.class);
            nmsDoubleArgMethod = resolveStatic("net.minecraft.commands.arguments.DoubleArgument", "doubleArg", double.class, double.class);
            nmsBoolArgMethod = resolveStatic("net.minecraft.commands.arguments.BooleanArgument", "bool");
            nmsStringWordMethod = resolveStatic("net.minecraft.commands.arguments.StringArgument", "word");
            nmsStringQuotedMethod = resolveStatic("net.minecraft.commands.arguments.StringArgument", "string");
            nmsStringGreedyMethod = resolveStatic("net.minecraft.commands.arguments.StringArgument", "greedyString");
        } else {
            nmsIntegerArgMethod = null;
            nmsLongArgMethod = null;
            nmsFloatArgMethod = null;
            nmsDoubleArgMethod = null;
            nmsBoolArgMethod = null;
            nmsStringWordMethod = null;
            nmsStringQuotedMethod = null;
            nmsStringGreedyMethod = null;
        }
        // Detect Minecraft 26.4+ Spigot ParseBox / SuggestionBox fields on Commands
        Field sugField = null;
        Field parseField = null;
        Method sugFactory = null;
        Method parseFactory = null;
        Class<?> sugBoxClass = ReflectionUtil.getClass("net.minecraft.commands.SuggestionBox");
        Class<?> parseBoxClass = ReflectionUtil.getClass("net.minecraft.commands.ParseBox");
        if (sugBoxClass != null && parseBoxClass != null) {
            sugField = Arrays.stream(vanillaCommandDispatcherInstance.getClass().getDeclaredFields())
                    .filter(f -> f.getType() == sugBoxClass)
                    .findFirst().orElse(null);
            parseField = Arrays.stream(vanillaCommandDispatcherInstance.getClass().getDeclaredFields())
                    .filter(f -> f.getType() == parseBoxClass)
                    .findFirst().orElse(null);
            if (sugField != null) sugField.setAccessible(true);
            if (parseField != null) parseField.setAccessible(true);
            sugFactory = resolveStatic("net.minecraft.commands.SuggestionBox", "fromFullTree", CommandDispatcher.class);
            parseFactory = resolveStatic("net.minecraft.commands.ParseBox", "fromFullTree", CommandDispatcher.class);
        }
        commandsSuggestionBoxField = sugField;
        commandsParseBoxField = parseField;
        suggestionBoxFromFullTreeMethod = sugFactory;
        parseBoxFromFullTreeMethod = parseFactory;

        java.util.function.Predicate<Object> alwaysPass = null;
        Class<?> permProviderClass = ReflectionUtil.getClass("net.minecraft.server.permissions.PermissionProviderCheck");
        if (permProviderClass != null) {
            try {
                Field f = permProviderClass.getField("ALWAYS_PASS");
                alwaysPass = (java.util.function.Predicate<Object>) f.get(null);
            } catch (NoSuchFieldException | IllegalAccessException ignored) {
            }
        }
        permissionProviderAlwaysPass = alwaysPass;

        Class<?> csIface = ReflectionUtil.getClass("net.minecraft.commands.suggestions.CustomSuggestion");
        Class<?> csServerOnlyIface = ReflectionUtil.getClass("net.minecraft.commands.suggestions.ServerOnlyCustomSuggestion");
        Class<?> csWrap = ReflectionUtil.getClass("net.minecraft.commands.suggestions.CustomSuggestion$BrigadierWrapper");
        Class<?> askSrv = ReflectionUtil.getClass("net.minecraft.commands.suggestions.AskServer");
        Constructor<?> csCtor = null;
        Object askInst = null;
        if (csIface != null && csServerOnlyIface != null && csWrap != null && askSrv != null) {
            try {
                csCtor = csWrap.getConstructor(csIface);
                csCtor.setAccessible(true);
                askInst = askSrv.getField("INSTANCE").get(null);
            } catch (NoSuchMethodException | NoSuchFieldException | IllegalAccessException ignored) {
            }
        }
        customSuggestionInterface = csServerOnlyIface;
        customSuggestionWrapperClass = csWrap;
        customSuggestionWrapperConstructor = csCtor;
        askServerInstance = askInst;
    }

    private static Method resolveStatic(String className, String methodName, Class<?>... params) {
        Class<?> clazz = ReflectionUtil.getClass(className);
        if (clazz == null) {
            return null;
        }
        try {
            Method method = clazz.getMethod(methodName, params);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void registerCommand(LiteralCommandNode<?> node) {
        LiteralCommandNode<Object> toRegister = (LiteralCommandNode<Object>) node;
        if (serializableBrigadierWrapperClass != null) {
            boolean adaptPredicatesForSpigot = PlayerDollAPI.getServerBranch() == AbsServerBranch.SPIGOT
                    && permissionProviderAlwaysPass != null;
            toRegister = (LiteralCommandNode<Object>) adaptNode(toRegister, null, adaptPredicatesForSpigot);
        }
        brigadierDispatcher.getRoot().removeCommand(toRegister.getName());
        brigadierDispatcher.getRoot().addChild(toRegister);

        if (PlayerDollAPI.getServerBranch() == AbsServerBranch.SPIGOT) {
            if (commandsSuggestionBoxField != null && suggestionBoxFromFullTreeMethod != null) {
                ReflectionUtil.setField(commandsSuggestionBoxField, vanillaCommandDispatcherInstance,
                        ReflectionUtil.invokeStaticMethod(suggestionBoxFromFullTreeMethod, brigadierDispatcher));
            }
            if (commandsParseBoxField != null && parseBoxFromFullTreeMethod != null) {
                ReflectionUtil.setField(commandsParseBoxField, vanillaCommandDispatcherInstance,
                        ReflectionUtil.invokeStaticMethod(parseBoxFromFullTreeMethod, brigadierDispatcher));
            }
            Command wrapperCommand = (Command) ReflectionUtil.newInstance(vanillaCommandWrapperConstructor, vanillaCommandDispatcherInstance, toRegister);
            simpleCommandMap.register("minecraft", wrapperCommand);
        }
    }

    @SuppressWarnings("unchecked")
    private static CommandNode<Object> adaptNode(CommandNode<Object> original,
                                                 java.util.function.Predicate<Object> inheritedReq,
                                                 boolean adaptPredicatesForSpigot) {
        CommandNode<Object> cached = ADAPTED_NODES.get(original);
        if (cached != null) {
            return cached;
        }

        java.util.function.Predicate<Object> nodeReq = original.getRequirement();
        java.util.function.Predicate<Object> combinedReq;
        if (inheritedReq == null) {
            combinedReq = nodeReq;
        } else if (nodeReq == null) {
            combinedReq = inheritedReq;
        } else {
            combinedReq = src -> inheritedReq.test(src) && nodeReq.test(src);
        }

        com.mojang.brigadier.Command<Object> origCommand = original.getCommand();
        com.mojang.brigadier.Command<Object> guardedCommand = origCommand;
        if (adaptPredicatesForSpigot && origCommand != null && combinedReq != null) {
            final java.util.function.Predicate<Object> guard = combinedReq;
            guardedCommand = ctx -> guard.test(ctx.getSource()) ? origCommand.run(ctx) : 0;
        }

        java.util.function.Predicate<Object> effectiveReq = adaptPredicatesForSpigot
                ? permissionProviderAlwaysPass
                : nodeReq;

        CommandNode<Object> redirectTarget = original.getRedirect() != null
                ? adaptNode(original.getRedirect(), null, adaptPredicatesForSpigot)
                : null;
        CommandNode<Object> rebuilt;

        if (original instanceof LiteralCommandNode<Object> lit) {
            LiteralArgumentBuilder<Object> builder = LiteralArgumentBuilder.literal(lit.getLiteral())
                    .requires(effectiveReq)
                    .executes(guardedCommand);
            if (redirectTarget != null) {
                builder.forward(redirectTarget, lit.getRedirectModifier(), lit.isFork());
            }
            rebuilt = builder.build();
        } else if (original instanceof ArgumentCommandNode<Object, ?> arg) {
            ArgumentType<?> adaptedType = adaptArgumentType(arg.getType());
            SuggestionProvider<Object> suggestions = adaptPredicatesForSpigot
                    ? adaptSuggestionProvider((SuggestionProvider<Object>) arg.getCustomSuggestions())
                    : (SuggestionProvider<Object>) arg.getCustomSuggestions();
            RequiredArgumentBuilder<Object, Object> builder = RequiredArgumentBuilder.<Object, Object>argument(arg.getName(), (ArgumentType<Object>) adaptedType)
                    .requires(effectiveReq)
                    .executes(guardedCommand)
                    .suggests(suggestions);
            if (redirectTarget != null) {
                builder.forward(redirectTarget, arg.getRedirectModifier(), arg.isFork());
            }
            rebuilt = builder.build();
        } else {
            return original;
        }

        ADAPTED_NODES.put(original, rebuilt);
        for (CommandNode<Object> child : original.getChildren()) {
            rebuilt.addChild(adaptNode(child, combinedReq, adaptPredicatesForSpigot));
        }
        return rebuilt;
    }

    @SuppressWarnings("unchecked")
    private static SuggestionProvider<Object> adaptSuggestionProvider(SuggestionProvider<Object> provider) {
        if (provider == null
                || customSuggestionInterface == null
                || customSuggestionWrapperClass == null
                || customSuggestionWrapperConstructor == null
                || askServerInstance == null
                || customSuggestionWrapperClass.isInstance(provider)) {
            return provider;
        }
        Object proxy = Proxy.newProxyInstance(
                customSuggestionInterface.getClassLoader(),
                new Class<?>[]{customSuggestionInterface},
                (p, method, args) -> switch (method.getName()) {
                    case "generate" -> provider.getSuggestions(
                            (CommandContext<Object>) args[args.length - 2],
                            (SuggestionsBuilder) args[args.length - 1]);
                    case "serializable" -> askServerInstance;
                    case "toString" -> "PlayerDollCustomSuggestion(" + provider + ")";
                    case "hashCode" -> System.identityHashCode(p);
                    case "equals" -> p == args[0];
                    default -> null;
                }
        );
        return (SuggestionProvider<Object>) ReflectionUtil.newInstance(customSuggestionWrapperConstructor, proxy);
    }

    private static ArgumentType<?> adaptArgumentType(ArgumentType<?> type) {
        if (type == null || serializableBrigadierWrapperClass.isInstance(type)) {
            return type;
        }
        if (type instanceof IntegerArgumentType intType && nmsIntegerArgMethod != null) {
            return (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsIntegerArgMethod, intType.getMinimum(), intType.getMaximum());
        }
        if (type instanceof StringArgumentType strType) {
            return switch (strType.getType()) {
                case SINGLE_WORD -> nmsStringWordMethod != null ? (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsStringWordMethod) : type;
                case QUOTABLE_PHRASE -> nmsStringQuotedMethod != null ? (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsStringQuotedMethod) : type;
                case GREEDY_PHRASE -> nmsStringGreedyMethod != null ? (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsStringGreedyMethod) : type;
            };
        }
        if (type instanceof BoolArgumentType && nmsBoolArgMethod != null) {
            return (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsBoolArgMethod);
        }
        if (type instanceof DoubleArgumentType dblType && nmsDoubleArgMethod != null) {
            return (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsDoubleArgMethod, dblType.getMinimum(), dblType.getMaximum());
        }
        if (type instanceof FloatArgumentType fltType && nmsFloatArgMethod != null) {
            return (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsFloatArgMethod, fltType.getMinimum(), fltType.getMaximum());
        }
        if (type instanceof LongArgumentType lngType && nmsLongArgMethod != null) {
            return (ArgumentType<?>) ReflectionUtil.invokeStaticMethod(nmsLongArgMethod, lngType.getMinimum(), lngType.getMaximum());
        }
        return type;
    }
}
