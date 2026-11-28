package me.teajay.lingocraft.client.gui;

import me.teajay.lingocraft.LingoCraft;
import me.teajay.lingocraft.core.config.LingoConfig;
import me.teajay.lingocraft.core.data.LanguageData;
import me.teajay.lingocraft.data.LanguageDownloads;
import me.teajay.lingocraft.lang.LingoLanguages;
import me.teajay.lingocraft.speech.MicrophoneTest;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Lets the player choose the native and the learned language, downloads the speech model and tests the microphone.
 * Opens by itself on the title screen as long as nothing is configured, and from the mod list.
 */
public class LanguageSetupScreen extends Screen {
    private static final int WIDTH = 310;
    private static final int MIC_SECONDS = 3;

    private final @Nullable Screen parent;
    private String nativeLanguage;
    private String targetLanguage;

    private HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private StringWidget sameLanguageWarning;
    private StringWidget speechStatus;
    private StringWidget micStatus;
    private Button downloadButton;
    private Button micButton;
    private Button doneButton;
    private @Nullable CompletableFuture<MicrophoneTest.Result> micTest;
    private Component micMessage = Component.empty();

    public LanguageSetupScreen(@Nullable Screen parent) {
        super(Component.translatable("lingocraft.setup.title"));
        this.parent = parent;
        LingoConfig config = LingoCraft.config();
        if (config.isConfigured()) {
            nativeLanguage = config.nativeLanguage;
            targetLanguage = config.targetLanguage;
        }
    }

    @Override
    protected void init() {
        if (nativeLanguage == null) {
            String game = minecraft.getLanguageManager().getSelected();
            nativeLanguage = LingoConfig.SUPPORTED_LANGUAGES.contains(game) ? game : "en_us";
            targetLanguage = LingoConfig.SUPPORTED_LANGUAGES.stream().filter(code -> !code.equals(nativeLanguage)).findFirst().orElseThrow();
        }

        layout = new HeaderAndFooterLayout(this, 33, 36);
        layout.addTitleHeader(title, font);
        LinearLayout content = layout.addToContents(LinearLayout.vertical().spacing(6));
        content.defaultCellSetting().alignHorizontallyCenter();
        content.addChild(new MultiLineTextWidget(Component.translatable("lingocraft.setup.intro"), font).setMaxWidth(WIDTH).setCentered(true));

        List<String> languages = LingoConfig.SUPPORTED_LANGUAGES;
        content.addChild(CycleButton.builder(this::languageName, nativeLanguage).withValues(languages)
                .create(0, 0, WIDTH, 20, Component.translatable("lingocraft.setup.native"), (button, value) -> {
                    nativeLanguage = value;
                    updateStatus();
                }));
        content.addChild(CycleButton.builder(this::languageName, targetLanguage).withValues(languages)
                .create(0, 0, WIDTH, 20, Component.translatable("lingocraft.setup.target"), (button, value) -> {
                    targetLanguage = value;
                    updateStatus();
                }));
        sameLanguageWarning = content.addChild(new StringWidget(WIDTH, 9, Component.empty(), font));

        speechStatus = content.addChild(new StringWidget(WIDTH, 9, Component.empty(), font));
        LinearLayout buttons = content.addChild(LinearLayout.horizontal().spacing(10));
        downloadButton = buttons.addChild(Button.builder(Component.translatable("lingocraft.setup.download"), button -> download()).width(150).build());
        micButton = buttons.addChild(Button.builder(Component.translatable("lingocraft.setup.mic_test"), button -> startMicTest()).width(150).build());
        micStatus = content.addChild(new StringWidget(WIDTH, 9, Component.empty(), font));

        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(10));
        doneButton = footer.addChild(Button.builder(Component.translatable("lingocraft.setup.done"), button -> done()).width(150).build());
        footer.addChild(Button.builder(Component.translatable(LingoCraft.config().isConfigured() ? "gui.cancel" : "lingocraft.setup.later"),
                button -> onClose()).width(150).build());

        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
        updateStatus();
    }

    private Component languageName(String code) {
        LanguageInfo info = minecraft.getLanguageManager().getLanguage(code);
        return info == null ? Component.literal(code) : info.toComponent();
    }

    private Optional<LanguageData> speechModel() {
        return LanguageData.find(targetLanguage, LanguageData.Kind.SPEECH_MODEL);
    }

    private void download() {
        speechModel().ifPresent(LanguageDownloads::start);
        updateStatus();
    }

    private void startMicTest() {
        Optional<java.nio.file.Path> model = speechModel().flatMap(LanguageDownloads::installed);
        micTest = MicrophoneTest.run(MIC_SECONDS, model);
        micMessage = Component.translatable("lingocraft.setup.mic_listening", MIC_SECONDS).withStyle(ChatFormatting.YELLOW);
        updateStatus();
    }

    private void done() {
        LingoCraft.setConfig(new LingoConfig(nativeLanguage, targetLanguage));
        LingoLanguages.onLanguageReload(minecraft.getResourceManager());
        speechModel().ifPresent(LanguageDownloads::start);
        onClose();
    }

    @Override
    public void tick() {
        if (micTest != null && micTest.isDone()) {
            micMessage = micResult(micTest.join());
            micTest = null;
        }
        updateStatus();
    }

    private Component micResult(MicrophoneTest.Result result) {
        if (!result.microphone()) {
            return Component.translatable("lingocraft.setup.mic_none").withStyle(ChatFormatting.RED);
        }
        int level = (int) Math.round(result.level() * 100);
        if (result.silent()) {
            return Component.translatable("lingocraft.setup.mic_silent").withStyle(ChatFormatting.RED);
        }
        if (result.text().isEmpty()) {
            return Component.translatable("lingocraft.setup.mic_level", level).withStyle(ChatFormatting.GREEN);
        }
        return Component.translatable("lingocraft.setup.mic_heard", level, result.text()).withStyle(ChatFormatting.GREEN);
    }

    private void updateStatus() {
        if (speechStatus == null) {
            return;
        }
        boolean same = nativeLanguage.equals(targetLanguage);
        sameLanguageWarning.setMessage(same ? Component.translatable("lingocraft.setup.same_language").withStyle(ChatFormatting.RED) : Component.empty());
        doneButton.active = !same;

        Optional<LanguageData> model = speechModel();
        boolean installed = model.map(LanguageDownloads::isInstalled).orElse(false);
        Optional<LanguageDownloads.Download> download = model.flatMap(LanguageDownloads::download);
        boolean running = download.map(d -> d.state() == LanguageDownloads.State.RUNNING).orElse(false);
        Component status;
        if (model.isEmpty()) {
            status = Component.translatable("lingocraft.setup.speech_unavailable").withStyle(ChatFormatting.GRAY);
        } else if (installed) {
            status = Component.translatable("lingocraft.setup.speech_installed").withStyle(ChatFormatting.GREEN);
        } else if (running) {
            status = Component.translatable("lingocraft.setup.speech_downloading", (int) Math.round(download.get().progress() * 100)).withStyle(ChatFormatting.YELLOW);
        } else if (download.map(d -> d.state() == LanguageDownloads.State.FAILED).orElse(false)) {
            status = Component.translatable("lingocraft.setup.speech_failed", download.get().error()).withStyle(ChatFormatting.RED);
        } else {
            status = Component.translatable("lingocraft.setup.speech_missing", megabytes(model.get().size())).withStyle(ChatFormatting.GRAY);
        }
        speechStatus.setMessage(status);
        downloadButton.active = model.isPresent() && !installed && !running;
        micButton.active = micTest == null;
        micStatus.setMessage(micMessage);
    }

    private static String megabytes(long bytes) {
        return String.format(Locale.ROOT, "%d MB", Math.round(bytes / 1_000_000.0));
    }

    @Override
    protected void repositionElements() {
        layout.arrangeElements();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
