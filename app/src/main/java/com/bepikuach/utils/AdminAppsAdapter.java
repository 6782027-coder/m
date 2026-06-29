package com.bepikuach.utils;

import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bepikuach.R;
import com.bepikuach.admin.DeviceAdminReceiver;

import java.util.ArrayList;
import java.util.List;

public class AdminAppsAdapter extends RecyclerView.Adapter<AdminAppsAdapter.ViewHolder> {

    private List<AppInfo> allApps;
    private List<AppInfo> filteredApps;
    private PrefManager prefManager;
    private DevicePolicyManager dpm;
    private ComponentName admin;

    public AdminAppsAdapter(List<AppInfo> apps, PrefManager prefManager,
                            DevicePolicyManager dpm, ComponentName admin) {
        this.allApps = apps;
        this.filteredApps = new ArrayList<>(apps);
        this.prefManager = prefManager;
        this.dpm = dpm;
        this.admin = admin;
    }

    public void filter(String query) {
        filteredApps = new ArrayList<>();
        if (query == null || query.isEmpty()) {
            filteredApps.addAll(allApps);
        } else {
            String lower = query.toLowerCase();
            for (AppInfo app : allApps) {
                if (app.name.toLowerCase().contains(lower) ||
                    app.packageName.toLowerCase().contains(lower)) {
                    filteredApps.add(app);
                }
            }
        }
        notifyDataSetChanged();
    }

    public List<AppInfo> getAllApps() {
        return allApps;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_app_admin, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppInfo app = filteredApps.get(position);
        holder.icon.setImageDrawable(app.icon);
        holder.name.setText(app.name);

        boolean isHidden = prefManager.isAppHidden(app.packageName);

        // מניעת טריגור מאזינים ישנים
        holder.switchApproved.setOnCheckedChangeListener(null);
        holder.switchHidden.setOnCheckedChangeListener(null);

        holder.switchApproved.setChecked(app.isApproved);
        holder.switchHidden.setChecked(isHidden);

        holder.icon.setAlpha(isHidden ? 0.4f : 1.0f);
        holder.name.setTextColor(isHidden ? 0xFF9E9E9E : 0xFF1A1A2E);

        // רקע שורה לפי סטטוס
        holder.itemView.setBackgroundColor(app.isApproved ? 0xFFF0F4FF : 0xFFFFFFFF);

        holder.switchApproved.setOnCheckedChangeListener((btn, checked) -> {
            app.isApproved = checked;
            for (AppInfo a : allApps) {
                if (a.packageName.equals(app.packageName)) { a.isApproved = checked; break; }
            }
            // שמור מיד
            java.util.Set<String> approved = prefManager.getApprovedApps();
            if (checked) approved.add(app.packageName);
            else approved.remove(app.packageName);
            prefManager.setApprovedApps(approved);
            holder.itemView.setBackgroundColor(checked ? 0xFFF0F4FF : 0xFFFFFFFF);
        });

        holder.switchHidden.setOnCheckedChangeListener((btn, checked) -> {
            java.util.Set<String> hidden = prefManager.getHiddenApps();
            if (checked) {
                hidden.add(app.packageName);
                try { dpm.setApplicationHidden(admin, app.packageName, true); } catch (Exception ignored) {}
                holder.icon.setAlpha(0.4f);
                holder.name.setTextColor(0xFF9E9E9E);
            } else {
                hidden.remove(app.packageName);
                try { dpm.setApplicationHidden(admin, app.packageName, false); } catch (Exception ignored) {}
                holder.icon.setAlpha(1.0f);
                holder.name.setTextColor(app.isApproved ? 0xFF1A1A2E : 0xFF1A1A2E);
            }
            prefManager.setHiddenApps(hidden);
        });
    }

    @Override
    public int getItemCount() {
        return filteredApps != null ? filteredApps.size() : 0;
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView icon;
        TextView name;
        SwitchCompat switchApproved;
        SwitchCompat switchHidden;

        ViewHolder(View view) {
            super(view);
            icon = view.findViewById(R.id.appIcon);
            name = view.findViewById(R.id.appName);
            switchApproved = view.findViewById(R.id.switchApproved);
            switchHidden = view.findViewById(R.id.switchHidden);
        }
    }
}
