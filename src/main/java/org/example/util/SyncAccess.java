package org.example.util;

import java.util.Set;
import java.util.Locale;
import org.example.service.SyncDatasetPlan;

/** Page users can trigger trusted cloud pulls, never peer exports or credential changes. */
public final class SyncAccess {
    private SyncAccess() {}

    public static boolean canSyncPage(String role, Set<String> views, String page) {
        return page != null && Set.of(RoleAccess.PAGE_USER_MANAGEMENT, RoleAccess.PAGE_KPI_PLANT_NAME,
                RoleAccess.PAGE_GEMBA_WALK_CONFIGURATION, RoleAccess.PAGE_LEADERSHIP_GEMBA_TRACKER_CONFIGURATION,
                RoleAccess.PAGE_ABNORMALITY_TRACKER_CONFIGURATION, RoleAccess.PAGE_PROCESS_CONFIRMATION_CONFIGURATION).contains(page)
                && RoleAccess.canViewPage(role, views, page);
    }

    public static boolean canReadStatus(String role, Set<String> views) {
        return views.stream().anyMatch(page -> canSyncPage(role, views, page));
    }

    public static boolean canRunSelection(String role, Set<String> views, String selection) {
        if (selection == null || selection.isBlank()) return false;
        try { SyncDatasetPlan.resolve(selection); }
        catch (IllegalArgumentException ex) { return false; }
        // Dependencies are selected by the trusted server plan, not supplied as
        // arbitrary writes by the caller. Check every explicitly requested dataset.
        for (String line : selection.split("\\R")) {
            if (line.isBlank()) continue;
            String dataset = line.trim().split(":", -1)[0].trim().toLowerCase(Locale.ROOT);
            String page = switch (dataset) {
                case "users" -> RoleAccess.PAGE_USER_MANAGEMENT;
                case "plant-master" -> RoleAccess.PAGE_KPI_PLANT_NAME;
                case "walk-master", "gemba-walk" -> RoleAccess.PAGE_GEMBA_WALK_CONFIGURATION;
                case "kaizen-master", "gemba-kaizen" -> RoleAccess.PAGE_LEADERSHIP_GEMBA_TRACKER_CONFIGURATION;
                case "abnormality-master", "abnormality" -> RoleAccess.PAGE_ABNORMALITY_TRACKER_CONFIGURATION;
                case "process-master", "process-confirmation" -> RoleAccess.PAGE_PROCESS_CONFIRMATION_CONFIGURATION;
                default -> "";
            };
            if (!canSyncPage(role, views, page)) return false;
        }
        return true;
    }
}
