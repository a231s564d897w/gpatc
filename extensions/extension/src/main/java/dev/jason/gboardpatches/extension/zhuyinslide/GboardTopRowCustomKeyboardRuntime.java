package dev.jason.gboardpatches.extension.zhuyinslide;

import android.app.Dialog;
import android.content.Context;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Toast;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import dev.jason.gboardpatches.extension.toprowswipe.GboardCustomKeyboardProfileStore;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowFloatingPanelRuntime;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeKeyLayout;

/** Applies the selected 25-key Latin profile to Gboard's matching SoftKey views. */
public final class GboardTopRowCustomKeyboardRuntime {
    private static final String TAG = "GboardPatches";
    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";

    private static final Map<ClassLoader, WeakReference<GboardZhuyinSlideRuntimeSupport>>
            SUPPORTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<View, KeyMetadataState> KEY_METADATA_BY_VIEW =
            Collections.synchronizedMap(new WeakHashMap<>());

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
            GboardTopRowSwipeSettings.SlotText action =
                    GboardCustomKeyboardProfileStore.actionForLabel(view.getContext(), keyLabel);
            if (action == null || action.isJavaScript) {
                return originalMetadata;
            }
            Object patched = support.buildPressTextMetadata(
                    originalMetadata, action.displayText, action.commitText);
            if (patched == null || patched == originalMetadata) {
                return originalMetadata;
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
                label = "Create a group with 25 plain-text actions in Snippets & Scripts";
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
