package com.automation.testing.sourcecredentials;

import java.util.List;

public class BulkDetailes {

	public static List<String> newDeploymentStages() {
		return List.of("SO PENDING", "SP PENDING", "SR PENDING", "AT ACCEPTED", "HOP ALIGNMENT PENDING/PHY-AT ACCEPTED",
				"HOP ALIGNMENT PENDING/PHY-AT PENDING", "HOP ALIGNMENT PENDING/PHY-AT RAISED", "I&C PENDING",
				"MO PENDING", "PHY+SOFT AT PENDING", "PHY-AT ACCEPTED/SOFT-AT PENDING",
				"PHY-AT ACCEPTED/SOFT-AT RAISED", "PHY-AT ACCEPTED/SOFT-AT REJECTED", "PHY-AT PENDING/SOFT-AT ACCEPTED",
				"PHY-AT PENDING/SOFT-AT RAISED", "PHY-AT PENDING/SOFT-AT REJECTED", "PHY-AT RAISED/SOFT-AT ACCEPTED",
				"PHY-AT RAISED/SOFT-AT PENDING", "PHY-AT RAISED/SOFT-AT RAISED", "PHY-AT REJECTED/SOFT-AT ACCEPTED",
				"PHY-AT REJECTED/SOFT-AT PENDING", "PHY-AT REJECTED/SOFT-AT REJECTED", "Request For Cancellation",
				"RFAI PENDING", "TS PLAN RELEASE PENDING", "UPGRADE COMPLETED");
	}

	public static List<String> newTrafficShifting() {
		return List.of();
	}

	public static List<String> newDismantle() {
		return List.of();
	}

}
