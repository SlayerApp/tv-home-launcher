package com.gathin.tvhome;

import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Visibility only: unchecking never disables or clears an application. */
public final class AppleAppsActivity extends AppleUi {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        screen(getString(R.string.apple_apps));
        section(getString(R.string.apple_on_home));
        visibilityRow(getString(R.string.apple_tv_tile), LibraryApps.tvTileVisible(this),
                visible -> LibraryApps.saveTvTileVisibility(this, visible));
        Config config = Config.load(this);
        Set<String> hidden = new HashSet<>(config.hiddenApps);
        Set<String> added = LibraryApps.load(this);
        Set<String> removed = LibraryApps.loadRemoved(this);
        List<ResolveInfo> apps = new ArrayList<>(getPackageManager().queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0));
        apps.sort(Comparator.comparing(a -> String.valueOf(a.loadLabel(getPackageManager())), String.CASE_INSENSITIVE_ORDER));
        Set<String> seen = new HashSet<>();
        for (ResolveInfo app : apps) {
            if (app.activityInfo == null || !app.activityInfo.exported) continue;
            String pkg = app.activityInfo.packageName;
            if (pkg.equals(getPackageName()) || pkg.equals("com.codex.tvoldmenu") || !seen.add(pkg)
                    || pkg.toLowerCase(java.util.Locale.ROOT).contains("factory")) continue;
            String label = Cards.cleanLabel(String.valueOf(app.loadLabel(getPackageManager())), pkg);
            boolean visible = LibraryApps.visible(true, hidden.contains(pkg), added.contains(pkg), removed.contains(pkg));
            visibilityRow(label, visible, next -> LibraryApps.save(this, pkg, next));
        }
    }

    private void visibilityRow(String label, boolean visible, Predicate<Boolean> save) {
        CheckBox mark = new CheckBox(this);
        mark.setButtonTintList(null);
        mark.setButtonDrawable(R.drawable.app_visibility_mark);
        mark.setBackground(null);
        // A textless CheckBox can measure shorter than its button on TV firmware.
        int diameter = mark.getButtonDrawable().getIntrinsicWidth();
        mark.setPadding(0, 0, 0, 0);
        mark.setWidth(diameter);
        mark.setHeight(diameter);
        mark.setFocusable(false);
        mark.setClickable(false);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        mark.setChecked(visible);
        LinearLayout item = row(label, mark);
        item.setContentDescription(description(label, visible));
        item.setOnClickListener(v -> {
            boolean next = !mark.isChecked();
            if (!save.test(next)) {
                Toast.makeText(this, R.string.apple_save_choice_error, Toast.LENGTH_SHORT).show();
                return;
            }
            mark.setChecked(next);
            item.setContentDescription(description(label, next));
            changed();
        });
        item.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setClassName(CheckBox.class.getName());
                info.setCheckable(true);
                info.setChecked(mark.isChecked());
            }
        });
    }

    private String description(String label, boolean visible) {
        return label + ", " + getString(visible ? R.string.apple_shown : R.string.apple_hidden);
    }
}
