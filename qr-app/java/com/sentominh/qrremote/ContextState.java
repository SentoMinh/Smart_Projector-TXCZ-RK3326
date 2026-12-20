package com.sentominh.qrremote;

import android.accessibilityservice.AccessibilityService;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Live context of what is happening on the projector screen, built from the
 * AccessibilityService window tree:
 *   - foreground package / class / friendly app name / profile (home, media, browser, settings, ...)
 *   - whether an editable text field is present (so the phone can show search/typing UI)
 *   - detected dialog button labels (Allow, Deny, OK, Cancel, ...) so the phone can tap them
 *     directly via AccessibilityNodeInfo.ACTION_CLICK and set text via ACTION_SET_TEXT.
 */
public final class ContextState {
    private static final String HOME_PKG = "com.spocky.projengmenu";

    private static final Set<String> SYSTEM_DIALOG_PKGS = new HashSet<>(Arrays.asList(
            "android", "com.android.systemui",
            "com.android.permissioncontroller", "com.google.android.permissioncontroller",
            "com.android.packageinstaller", "com.google.android.packageinstaller"));

    private static final Set<String> STRONG_DIALOG_LABELS = new HashSet<>(Arrays.asList(
            "allow", "deny", "accept", "decline", "ok", "cancel", "yes", "no",
            "got it", "try again", "wait", "while using the app", "only this time",
            "don't allow", "don't ask again", "block", "dismiss", "retry",
            "force close", "close app", "not now", "never", "grant"));

    private static final Set<String> DIALOG_LABELS = new HashSet<>(STRONG_DIALOG_LABELS);
    static {
        DIALOG_LABELS.add("close");
        DIALOG_LABELS.add("continue");
        DIALOG_LABELS.add("skip");
        DIALOG_LABELS.add("next");
        DIALOG_LABELS.add("done");
        DIALOG_LABELS.add("install");
        DIALOG_LABELS.add("update");
        DIALOG_LABELS.add("uninstall");
        DIALOG_LABELS.add("open");
        DIALOG_LABELS.add("sign in");
        DIALOG_LABELS.add("power off");
        DIALOG_LABELS.add("restart");
        DIALOG_LABELS.add("reboot");
        DIALOG_LABELS.add("shut down");
        DIALOG_LABELS.add("shutdown");
        DIALOG_LABELS.add("emergency");
        DIALOG_LABELS.add("screenshot");
        DIALOG_LABELS.add("lockdown");
        DIALOG_LABELS.add("airplane mode");
        DIALOG_LABELS.add("turn off");
    }

    private static volatile String pkg = "";
    private static volatile String cls = "";
    private static volatile String[] dialogLabels = new String[0];
    private static volatile boolean editable = false;
    private static volatile String editableHint = "";
    private static volatile long updatedAt = 0;
    private static volatile Set<String> imePackages = new HashSet<>();

    private ContextState() {
    }

    public static void setForeground(String newPkg, CharSequence newCls) {
        if (newPkg == null || newPkg.isEmpty() || isImePackage(newPkg)) return;
        pkg = newPkg;
        cls = newCls == null ? "" : newCls.toString();
    }

    public static String foregroundPkg() {
        return pkg;
    }

    public static boolean hasEditable() {
        return editable;
    }

    public static String hint() {
        return editableHint;
    }

    /** Packages of installed soft keyboards (IME), collected from InputMethodManager. */
    public static void setImePackages(Set<String> pkgs) {
        imePackages = pkgs == null ? new HashSet<>() : new HashSet<>(pkgs);
    }

    public static boolean isImePackage(String p) {
        if (p == null || p.isEmpty()) return false;
        if (imePackages.contains(p)) return true;
        return p.toLowerCase(Locale.ROOT).contains("inputmethod");
    }

    public static boolean isImeWindow(String p, String clsName) {
        if (isImePackage(p)) return true;
        if (clsName == null) return false;
        return clsName.contains("SoftInputWindow") || clsName.contains("InputMethodService");
    }

    public static String appName(String p) {
        if (p == null) return "";
        if (isImePackage(p)) return "Keyboard";
        switch (p) {
            case HOME_PKG: return "Projectivy home";
            case "org.smarttube.stable": return "SmartTube";
            case "com.google.android.youtube.tv": return "YouTube TV";
            case "com.netflix.mediaclient": return "Netflix";
            case "com.disney.disneyplus": return "Disney+";
            case "com.amazon.avod.thirdpartyclient": return "Prime Video";
            case "org.videolan.vlc": return "VLC";
            case "com.limelight": return "Moonlight";
            case "com.aurora.store": return "Aurora Store";
            case "com.android.chrome": return "Chrome";
            case "com.android.tv.settings": return "Settings";
            case "com.android.settings": return "Stock Settings";
            case "com.android.systemui": return "System UI";
            case "android": return "Android";
            case "com.android.permissioncontroller":
            case "com.google.android.permissioncontroller":
            case "com.android.packageinstaller":
            case "com.google.android.packageinstaller": return "Permission dialog";
            default: {
                int i = p.lastIndexOf('.');
                String tail = i >= 0 && i + 1 < p.length() ? p.substring(i + 1) : p;
                return tail.isEmpty() ? p : Character.toUpperCase(tail.charAt(0)) + tail.substring(1);
            }
        }
    }

    public static String profile(String p) {
        if (p == null) return "other";
        if (isImePackage(p)) return "system";
        switch (p) {
            case HOME_PKG: return "home";
            case "org.smarttube.stable":
            case "com.google.android.youtube.tv":
            case "com.netflix.mediaclient":
            case "com.disney.disneyplus":
            case "com.amazon.avod.thirdpartyclient":
            case "org.videolan.vlc":
            case "com.limelight":
                return "media";
            case "com.android.chrome":
                return "browser";
            case "com.android.tv.settings":
            case "com.android.settings":
                return "settings";
            case "android":
            case "com.android.systemui":
            case "com.android.permissioncontroller":
            case "com.google.android.permissioncontroller":
            case "com.android.packageinstaller":
            case "com.google.android.packageinstaller":
                return "system";
            default:
                return "other";
        }
    }

    public static String snapshotJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"ok\":true,\"pkg\":\"").append(RemoteHttpServer.jsonEsc(pkg))
                .append("\",\"cls\":\"").append(RemoteHttpServer.jsonEsc(cls))
                .append("\",\"app\":\"").append(RemoteHttpServer.jsonEsc(appName(pkg)))
                .append("\",\"profile\":\"").append(profile(pkg))
                .append("\",\"editable\":").append(editable)
                .append(",\"hint\":\"").append(RemoteHttpServer.jsonEsc(editableHint))
                .append("\",\"dialog\":[");
        String[] dl = dialogLabels;
        for (int i = 0; i < dl.length; i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(RemoteHttpServer.jsonEsc(dl[i])).append('"');
        }
        sb.append("],\"updatedAt\":").append(updatedAt).append('}');
        return sb.toString();
    }

    /** Scan the accessibility window tree (throttled by HomeWatcherService). */
    public static void scan(AccessibilityService svc) {
        if (svc == null) return;
        boolean foundEditable = false;
        String hint = "";
        String[] bestDialog = new String[0];

        List<AccessibilityNodeInfo> roots = candidates(svc);

        for (AccessibilityNodeInfo root : roots) {
            String rootPkg = str(root.getPackageName());
            String rootCls = str(root.getClassName());
            ScanResult r = scanRoot(root);
            if (r.editable && !foundEditable) {
                foundEditable = true;
                hint = r.hint;
            }
            if (!r.dialog.isEmpty()) {
                boolean systemWindow = SYSTEM_DIALOG_PKGS.contains(rootPkg)
                        || rootCls.toLowerCase(Locale.ROOT).contains("dialog")
                        || rootCls.toLowerCase(Locale.ROOT).contains("alert");
                boolean strongTwo = false;
                int strongCount = 0;
                for (String label : r.dialog) {
                    if (STRONG_DIALOG_LABELS.contains(label.toLowerCase(Locale.ROOT))) strongCount++;
                }
                if ((systemWindow && r.dialog.size() >= 1) || strongCount >= 2) {
                    if (r.dialog.size() > bestDialog.length) bestDialog = r.dialog.toArray(new String[0]);
                }
            }
        }

        editable = foundEditable;
        editableHint = hint;
        dialogLabels = bestDialog;
        updatedAt = System.currentTimeMillis();
    }

    private static final class ScanResult {
        boolean editable;
        String hint = "";
        LinkedHashSet<String> dialog = new LinkedHashSet<>();
    }

    private static ScanResult scanRoot(AccessibilityNodeInfo root) {
        ScanResult result = new ScanResult();
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int visited = 0;
        while (!q.isEmpty() && visited < 260) {
            AccessibilityNodeInfo n = q.poll();
            if (n == null) continue;
            visited++;
            try {
                String text = str(n.getText());
                String desc = str(n.getContentDescription());
                String label = text.isEmpty() ? desc : text;
                label = label.trim();
                boolean edit = n.isEditable() || str(n.getClassName()).contains("EditText");
                if (edit) {
                    if (!result.editable) {
                        result.editable = true;
                        String hintText = text.isEmpty() ? str(n.getHintText()) : text;
                        result.hint = hintText;
                    }
                } else if (n.isClickable() && !label.isEmpty()) {
                    String clean = label.replaceAll("\\s+", " ");
                    if (clean.length() <= 28) {
                        String lower = clean.toLowerCase(Locale.ROOT);
                        if (DIALOG_LABELS.contains(lower) && result.dialog.size() < 6) {
                            result.dialog.add(clean);
                        }
                    }
                }
                int count = n.getChildCount();
                for (int i = 0; i < count && visited + q.size() < 300; i++) {
                    AccessibilityNodeInfo c = n.getChild(i);
                    if (c != null) q.add(c);
                }
            } catch (Exception ignored) {
            }
        }
        return result;
    }

    /** Click a clickable node with this label (exact match first, then contains). */
    public static boolean click(AccessibilityService svc, String want) {
        if (svc == null || want == null) return false;
        String target = want.trim();
        if (target.isEmpty()) return false;
        List<AccessibilityNodeInfo> roots = candidateRoots(svc);
        // pass 1: exact text / contentDescription match
        for (AccessibilityNodeInfo root : roots) {
            AccessibilityNodeInfo n = findClickable(root, target, true);
            if (n != null && clickNode(n)) return true;
        }
        // pass 2: contains
        for (AccessibilityNodeInfo root : roots) {
            AccessibilityNodeInfo n = findClickable(root, target, false);
            if (n != null && clickNode(n)) return true;
        }
        return false;
    }

    /** Click the first clickable node whose view id ends with the given suffix. */
    public static boolean clickViewId(AccessibilityService svc, String idSuffix) {
        if (svc == null || idSuffix == null || idSuffix.isEmpty()) return false;
        for (AccessibilityNodeInfo root : candidateRoots(svc)) {
            AccessibilityNodeInfo n = findById(root, idSuffix);
            if (n != null && clickNode(n)) return true;
        }
        return false;
    }

    private static AccessibilityNodeInfo findById(AccessibilityNodeInfo root, String idSuffix) {
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int visited = 0;
        String slashSuffix = "/" + idSuffix;
        while (!q.isEmpty() && visited < 400) {
            AccessibilityNodeInfo n = q.poll();
            if (n == null) continue;
            visited++;
            try {
                String id = n.getViewIdResourceName();
                if (id != null && (id.equals(idSuffix) || id.endsWith(slashSuffix))) {
                    return n;
                }
                int count = n.getChildCount();
                for (int i = 0; i < count && visited + q.size() < 450; i++) {
                    AccessibilityNodeInfo c = n.getChild(i);
                    if (c != null) q.add(c);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static boolean clickNode(AccessibilityNodeInfo n) {
        try {
            if (n.isClickable()) return n.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            AccessibilityNodeInfo p = n.getParent();
            for (int i = 0; p != null && i < 4; i++) {
                if (p.isClickable()) return p.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                p = p.getParent();
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    private static AccessibilityNodeInfo findClickable(AccessibilityNodeInfo root, String want, boolean exact) {
        ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
        q.add(root);
        int visited = 0;
        while (!q.isEmpty() && visited < 400) {
            AccessibilityNodeInfo n = q.poll();
            if (n == null) continue;
            visited++;
            try {
                String text = str(n.getText()).trim();
                String desc = str(n.getContentDescription()).trim();
                AccessibilityNodeInfo match = matchLabel(n, text, want, exact);
                if (match == null) match = matchLabel(n, desc, want, exact);
                if (match != null) return match;
                int count = n.getChildCount();
                for (int i = 0; i < count && visited + q.size() < 450; i++) {
                    AccessibilityNodeInfo c = n.getChild(i);
                    if (c != null) q.add(c);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static AccessibilityNodeInfo matchLabel(AccessibilityNodeInfo n, String label, String want, boolean exact) {
        if (label.isEmpty()) return null;
        boolean isMatch = exact ? label.equalsIgnoreCase(want) : label.toLowerCase(Locale.ROOT).contains(want.toLowerCase(Locale.ROOT));
        if (!isMatch) return null;
        try {
            if (n.isClickable()) return n;
            AccessibilityNodeInfo p = n.getParent();
            for (int i = 0; p != null && i < 4; i++) {
                if (p.isClickable()) return p;
                p = p.getParent();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    /** Set text on the focused editable field (or the first visible editable field). */
    public static boolean setText(AccessibilityService svc, String text) {
        if (svc == null || text == null) return false;
        List<AccessibilityNodeInfo> roots = candidateRoots(svc);
        // 1) focused editable node (prefer the real app window, IME windows are skipped)
        for (AccessibilityNodeInfo root : roots) {
            try {
                AccessibilityNodeInfo focus = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                if (focus != null && focus.isEditable() && setNodeText(focus, text)) return true;
            } catch (Exception ignored) {
            }
        }
        // 2) fallback: first visible editable node in the tree
        for (AccessibilityNodeInfo root : roots) {
            ArrayDeque<AccessibilityNodeInfo> q = new ArrayDeque<>();
            q.add(root);
            int visited = 0;
            while (!q.isEmpty() && visited < 350) {
                AccessibilityNodeInfo n = q.poll();
                if (n == null) continue;
                visited++;
                try {
                    if (n.isEditable() && n.isVisibleToUser()) {
                        n.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
                        if (setNodeText(n, text)) return true;
                    }
                    int count = n.getChildCount();
                    for (int i = 0; i < count && visited + q.size() < 400; i++) {
                        AccessibilityNodeInfo c = n.getChild(i);
                        if (c != null) q.add(c);
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return false;
    }

    private static boolean setNodeText(AccessibilityNodeInfo node, String text) {
        try {
            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
            return node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        } catch (Exception e) {
            return false;
        }
    }

    private static List<AccessibilityNodeInfo> candidateRoots(AccessibilityService svc) {
        return candidates(svc);
    }

    /** App window roots only: soft-keyboard (IME) windows are excluded. */
    private static List<AccessibilityNodeInfo> candidates(AccessibilityService svc) {
        List<AccessibilityNodeInfo> roots = new ArrayList<>();
        try {
            AccessibilityNodeInfo active = svc.getRootInActiveWindow();
            if (active != null && !isImePackage(str(active.getPackageName()))) roots.add(active);
        } catch (Exception ignored) {
        }
        try {
            List<AccessibilityWindowInfo> wins = svc.getWindows();
            if (wins != null) {
                for (AccessibilityWindowInfo w : wins) {
                    if (w == null) continue;
                    try {
                        if (w.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD) continue;
                        AccessibilityNodeInfo r = w.getRoot();
                        if (r != null && !isImePackage(str(r.getPackageName())) && !roots.contains(r)) {
                            roots.add(r);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return roots;
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString();
    }
}
