package dev.jason.gboardpatches.extension.zhuyinslide;

import android.app.Dialog;
import android.content.Context;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import dev.jason.gboardpatches.extension.toprowswipe.GboardCustomKeyboardProfileStore;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowFloatingPanelRuntime;
import dev.jason.gboardpatches.extension.toprowswipe.GboardTopRowSwipeSettings;

/** Applies the selected 25-key Latin profile to Gboard's matching SoftKey views. */
public final class GboardTopRowCustomKeyboardRuntime {
    private static final String TAG = "GboardPatches";
    private static final String SOFT_KEY_VIEW_CLASS =
            "com.google.android.libraries.inputmethod.widgets.SoftKeyView";

    private static final Map<ClassLoader, WeakReference<GboardZhuyinSlideRuntimeSupport>>
            SUPPORTS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, Object> ORIGINAL_METADATA_BY_PATCHED =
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
        Object originalMetadata = resolveOriginalMetadata(metadata);
        try {
            GboardZhuyinSlideRuntimeSupport support =
                    supportFor(softKeyView.getClass().getClassLoader());
            String keyLabel = support.primaryLabel(originalMetadata);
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
            ORIGINAL_METADATA_BY_PATCHED.put(patched, originalMetadata);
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
        return profileId;
    }

    private static Object resolveOriginalMetadata(Object metadata) {
        Object original = ORIGINAL_METADATA_BY_PATCHED.get(metadata);
        return original != null ? original : metadata;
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
                        ? resolveOriginalMetadata(currentMetadata) : null;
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
