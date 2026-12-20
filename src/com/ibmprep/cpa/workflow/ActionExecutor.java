package com.ibmprep.cpa.workflow;

import java.util.Map;

/**
 * Simulates downstream RPA bots / ITSM API executions triggered by Watsonx Orchestrate.
 */
public class ActionExecutor {

    public String execute(String actionName, Map<String, String> entities) {
        String emp = entities.getOrDefault("employeeId", "requester");
        return switch (actionName) {
            case "TRIGGER_SELF_SERVICE_RESET_LINK" ->
                    "Dispatched single-use MFA password reset link to " + emp + ".";
            case "REFRESH_VPN_PROFILE_AND_SYNC_MFA" ->
                    "Refreshed VPN certificate profile and pushed token resync for " + emp + ".";
            case "CHECK_LICENSE_POOL_AND_DISPATCH_INSTALL" ->
                    "Verified license availability and queued silent install via Software Center for " + emp + ".";
            case "FETCH_POLICY_AND_OPEN_HR_CASE" ->
                    "Retrieved current leave/payroll policy link and opened confidential HR reference case for " + emp + ".";
            default ->
                    "No automated action configured; routed to human support queue.";
        };
    }
}
