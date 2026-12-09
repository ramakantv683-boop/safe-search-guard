package com.safesearch.guard;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class GuardAccessibilityService extends AccessibilityService {

    private long lastBlockTime = 0;

    private static final List<String> BLOCKED_TERMS = Arrays.asList(
            "porn", "xxx", "xvideos", "xnxx", "pornhub", "redtube",
            "youporn", "brazzers", "sex video", "nsfw", "nude", "hentai"
    );

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;

        String packageName = event.getPackageName() != null
                ? event.getPackageName().toString().toLowerCase(Locale.ROOT)
                : "";

        if (packageName.equals(getPackageName())) {
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        try {
            if (containsBlockedContent(root)) {
                long now = System.currentTimeMillis();
                if (now - lastBlockTime > 1200) {
                    lastBlockTime = now;
                    performGlobalAction(GLOBAL_ACTION_BACK);
                    Toast.makeText(this, "Blocked by Safe Search Guard", Toast.LENGTH_SHORT).show();
                }
            }
        } finally {
            root.recycle();
        }
    }

    private boolean containsBlockedContent(AccessibilityNodeInfo node) {
        if (node == null) return false;

        CharSequence text = node.getText();
        if (text != null && isBlockedText(text.toString())) {
            return true;
        }

        CharSequence desc = node.getContentDescription();
        if (desc != null && isBlockedText(desc.toString())) {
            return true;
        }

        int childCount = node.getChildCount();
        for (int i = 0; i < childCount; i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null) {
                boolean found = containsBlockedContent(child);
                child.recycle();
                if (found) return true;
            }
        }
        return false;
    }

    private boolean isBlockedText(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        for (String term : BLOCKED_TERMS) {
            if (lower.contains(term)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onInterrupt() {
    }
}
