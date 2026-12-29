package dev.jason.gboardpatches.extension.zhuyinslide;

import android.app.Dialog;
import android.content.Context;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

import dev.jason.gboardpatches.extension.toprowswipe.GboardCustomKeyboardProfileStore;
import dev.jason.gboardpatches.extension.toprowswipe.GboardQuickJsFeature;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowFloatingPanelRuntime;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeKeyLayout;

/** Applies the selected 25-key Latin profile to Gboard's matching SoftKey views. */
public final class GboardTopRowCustomKeyboardRuntime {
    private static final String TAG = "GboardPatches";
    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";
    static final String QUICK_JS_PAYLOAD_PREFIX = "__hc_qjs__:";

    private static final Map<ClassLoader, WeakReference<GboardZhuyinSlideRuntimeSupport>>
            SUPPORTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, KeyMetadataState> KEY_METADATA_BY_VIEW =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final WeakIdentityMap<GboardQuickJsFeature.QuickJsSlotConfig>
            QUICK_JS_ACTIONS_BY_METADATA = new WeakIdentityMap<>();

    private GboardTopRowCustomKeyboardRuntime() {
    }

    /**
     * SoftKey-family hook. Patched metadata is traced back to its source so switching profiles
     * never layers one custom action on top of another.
     */
    public static Object patchIncomingSoftKeyMetadata(Object softKeyView, Object metadata) {
        if (!(softKeyView instanceof View view) || metadata == null) {
            return metadata;
        }
        Object originalMetadata = resolveOriginalMetadata(view, metadata);
        try {
            GboardZhuyinSlideRuntimeSupport support =
                    supportFor(softKeyView.getClass().getClassLoader());
            String keyLabel = support.primaryLabel(originalMetadata);
            int keyIndex = GboardTopRowSwipeKeyLayout.indexForLabel(keyLabel);
            if (keyIndex < 0) {
                return originalMetadata;
            }
            int keyViewId = support.keyViewId(originalMetadata);
            if (keyIndex != 19
                    && !GboardTopRowSwipeKeyLayout.isEnglishQwertyKeyId(keyViewId)) {
                return originalMetadata;
            }
            GboardCustomKeyboardProfileStore.ProfileAction profileAction =
                    GboardCustomKeyboardProfileStore.profileActionForLabel(
                            view.getContext(), keyLabel);
            if (profileAction == null || profileAction.action == null) {
                return originalMetadata;
            }
            GboardTopRowSwipeSettings.SlotText action = profileAction.action;
            String pressPayload = action.isJavaScript
                    ? QUICK_JS_PAYLOAD_PREFIX : action.commitText;
            Object patched = support.buildPressTextMetadata(
                    originalMetadata, action.displayText, pressPayload);
            if (patched == null || patched == originalMetadata) {
                return originalMetadata;
            }
            if (action.isJavaScript) {
                QUICK_JS_ACTIONS_BY_METADATA.put(
                        patched,
                        new GboardQuickJsFeature.QuickJsSlotConfig(
                                profileAction.globalIndex,
                                action.scriptText,
                                action.timeoutMs,
                                action.autoUseAllInput));
            }
            GboardZhuyinSlideRuntime.inheritPatchedMetadata(originalMetadata, patched);
            rememberPatchedMetadata(view, originalMetadata, patched);
            return patched;
        } catch (Throwable failure) {
            logFailure("Failed to apply custom keyboard key metadata", failure);
            return originalMetadata;
        }
    }

    /** Called by the toolbar button to cycle profiles, including the stock-keyboard state. */
    public static String advanceActiveProfile(Context context) {
        if (context == null) {
            context = GboardTopRowFloatingPanelRuntime.activeInputMethodService();
        }
        String profileId = GboardCustomKeyboardProfileStore.advanceActiveProfile(context);
        refreshVisibleKeyboard();
        showActiveProfile(context, profileId);
        return profileId;
    }

    /** Copies a profile's QuickJS action when another metadata patch clones its SoftKeyDef. */
    public static void inheritPatchedMetadata(Object source, Object target) {
        if (source == null || target == null || source == target) {
            return;
        }
        GboardQuickJsFeature.QuickJsSlotConfig config =
                QUICK_JS_ACTIONS_BY_METADATA.get(source);
        if (config != null) {
            QUICK_JS_ACTIONS_BY_METADATA.put(target, config);
        }
    }

    /** Intercepts the custom-keyboard marker before Gboard can insert it as text. */
    public static boolean maybeConsumeQuickJsProfilePress(
            Object gestureDispatcher,
            Object tracker,
            Object action,
            Object actionData,
            Object keyMetadata) {
        if (!(action instanceof Enum<?> actionEnum) || !"PRESS".equals(actionEnum.name())) {
            return false;
        }
        if (keyMetadata == null) {
            return false;
        }
        try {
            ClassLoader loader = gestureDispatcher != null
                    ? gestureDispatcher.getClass().getClassLoader()
                    : keyMetadata.getClass().getClassLoader();
            GboardZhuyinSlideRuntimeSupport support = supportFor(loader);
            Object pressAction = support.pressAction(keyMetadata);
            boolean markerPresent =
                    QUICK_JS_PAYLOAD_PREFIX.equals(support.singlePayload(pressAction));
            if (!markerPresent && actionData != null) {
                try {
                    markerPresent = QUICK_JS_PAYLOAD_PREFIX.equals(
                            support.singlePayload(actionData));
                } catch (Throwable ignored) {
                    // Gboard's action-data wrapper is not always an ActionDef.
                }
            }
            if (!markerPresent) {
                return false;
            }

            GboardQuickJsFeature.QuickJsSlotConfig config =
                    QUICK_JS_ACTIONS_BY_METADATA.get(keyMetadata);
            if (config == null) {
                logFailure("Custom keyboard QuickJS marker has no script configuration", null);
                return true;
            }
            InputMethodService service =
                    GboardTopRowFloatingPanelRuntime.activeInputMethodService();
            if (service == null) {
                logFailure("InputMethodService unavailable for custom keyboard QuickJS action", null);
                return true;
            }
            GboardQuickJsFeature.consumePanelScript(service, service, config);
            return true;
        } catch (Throwable failure) {
            logFailure("Failed to dispatch custom keyboard QuickJS action", failure);
            return QUICK_JS_PAYLOAD_PREFIX.equals(safePressPayload(keyMetadata));
        }
    }

    private static String safePressPayload(Object metadata) {
        try {
            GboardZhuyinSlideRuntimeSupport support =
                    supportFor(metadata.getClass().getClassLoader());
            return support.singlePayload(support.pressAction(metadata));
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static final class WeakIdentityMap<V> {
        private final ReferenceQueue<Object> referenceQueue = new ReferenceQueue<>();
        private final Map<IdentityWeakReference, V> values = new HashMap<>();

        synchronized V get(Object key) {
            if (key == null) {
                return null;
            }
            purgeQueuedKeys();
            return values.get(new IdentityWeakReference(key));
        }

        synchronized void put(Object key, V value) {
            if (key == null) {
                return;
            }
            purgeQueuedKeys();
            values.put(new IdentityWeakReference(key, referenceQueue), value);
        }

        private void purgeQueuedKeys() {
            Reference<?> queued;
            while ((queued = referenceQueue.poll()) != null) {
                values.remove(queued);
            }
        }
    }

    private static final class IdentityWeakReference extends WeakReference<Object> {
        private final int identityHashCode;

        IdentityWeakReference(Object referent) {
            super(referent);
            identityHashCode = System.identityHashCode(referent);
        }

        IdentityWeakReference(Object referent, ReferenceQueue<Object> queue) {
            super(referent, queue);
            identityHashCode = System.identityHashCode(referent);
        }

        @Override
        public int hashCode() {
            return identityHashCode;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof IdentityWeakReference)) {
                return false;
            }
            Object referent = get();
            return referent != null && referent == ((IdentityWeakReference) other).get();
        }
    }

    private static Object resolveOriginalMetadata(View view, Object metadata) {
        synchronized (KEY_METADATA_BY_VIEW) {
            KeyMetadataState state = KEY_METADATA_BY_VIEW.get(view);
            if (state != null && state.patchedMetadata == metadata) {
                return state.originalMetadata;
            }
            KEY_METADATA_BY_VIEW.put(view, new KeyMetadataState(metadata, null));
            return metadata;
        }
    }

    private static void rememberPatchedMetadata(
            View view, Object originalMetadata, Object patchedMetadata) {
        synchronized (KEY_METADATA_BY_VIEW) {
            KEY_METADATA_BY_VIEW.put(
                    view, new KeyMetadataState(originalMetadata, patchedMetadata));
        }
    }

    private static final class KeyMetadataState {
        final Object originalMetadata;
        final Object patchedMetadata;

        KeyMetadataState(Object originalMetadata, Object patchedMetadata) {
            this.originalMetadata = originalMetadata;
            this.patchedMetadata = patchedMetadata;
        }
    }

    private static GboardZhuyinSlideRuntimeSupport supportFor(ClassLoader loader)
            throws ReflectiveOperationException {
        if (loader == null) {
            throw new ClassNotFoundException("Missing Gboard class loader");
        }
        synchronized (SUPPORTS) {
            WeakReference<GboardZhuyinSlideRuntimeSupport> reference = SUPPORTS.get(loader);
            GboardZhuyinSlideRuntimeSupport support =
                    reference != null ? reference.get() : null;
            if (support == null) {
                support = new GboardZhuyinSlideRuntimeSupport(loader);
                SUPPORTS.put(loader, new WeakReference<>(support));
            }
            return support;
        }
    }

    private static void showActiveProfile(Context context, String profileId) {
        if (context == null) {
            return;
        }
        try {
            int profileCount = GboardCustomKeyboardProfileStore.profileCount(context);
            String label;
            if (profileCount == 0) {
                label = "Create a group with 25 text or JavaScript actions in Snippets & Scripts";
            } else if (profileId == null || profileId.isEmpty()) {
                label = "Stock keyboard";
            } else {
                label = GboardCustomKeyboardProfileStore.activeProfileName(context);
                if (label == null || label.trim().isEmpty()) {
                    label = profileId;
                }
            }
            Toast.makeText(context, label, Toast.LENGTH_LONG).show();
        } catch (Throwable failure) {
            logFailure("Failed to show active custom keyboard profile", failure);
        }
    }

    private static void refreshVisibleKeyboard() {
        try {
            InputMethodService service =
                    GboardTopRowFloatingPanelRuntime.activeInputMethodService();
            if (service == null) {
                return;
            }
            Dialog dialog = service.getWindow();
            Window window = dialog != null ? dialog.getWindow() : null;
            View root = window != null ? window.getDecorView() : null;
            if (root != null) {
                root.post(() -> rebindVisibleKeys(root));
            }
        } catch (Throwable failure) {
            logFailure("Failed to schedule custom keyboard refresh", failure);
        }
    }

    private static void rebindVisibleKeys(View view) {
        if (view == null) {
            return;
        }
        if (SOFT_KEY_VIEW_CLASS.equals(view.getClass().getName())) {
            try {
                GboardZhuyinSlideRuntimeSupport support =
                        supportFor(view.getClass().getClassLoader());
                Object currentMetadata = support.currentMetadata(view);
                Object originalMetadata = currentMetadata != null
                        ? resolveOriginalMetadata(view, currentMetadata) : null;
                if (originalMetadata != null) {
                    support.rebindSoftKey(view, originalMetadata);
                }
            } catch (Throwable failure) {
                logFailure("Failed to rebind a custom keyboard key", failure);
            }
        }
        if (view instanceof ViewGroup group) {
            for (int index = 0; index < group.getChildCount(); index++) {
                rebindVisibleKeys(group.getChildAt(index));
            }
        }
    }

    private static void logFailure(String message, Throwable failure) {
        try {
            Log.w(TAG, message, failure);
        } catch (Throwable ignored) {
            // Runtime logging cannot affect Gboard's key binding path.
        }
    }
}
