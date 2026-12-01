package com.automation.testing.validation;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.automation.testing.data.ExcelSheetData;
import com.automation.testing.sourcecredentials.BulkDetailes;
import com.automation.testing.sourcecredentials.UserDetails;
import com.automation.testing.utile.ExcelOperationUtile;

public class BulkAssignmentDataValidation {
	private static final Logger log = LoggerFactory.getLogger(BulkAssignmentDataValidation.class);

	private static String BASE_PATH = "D:\\testingProject\\testing\\src\\main\\resources\\project_file\\bulk_assignment\\";

	private static List<String> reportColumns = List.of("Circle", "Plan ID", "ASSIGN TO DEPARTMENT", "ASSIGN TO USER",
			"AT TYPE");

	private static List<Map<String, List<List<String>>>> planStageMapList = new LinkedList<>();

	public static List<Map<String, List<List<String>>>> getReportValidations() {
		generateBulkAssignmentReport();
		return planStageMapList;
	}

	private static void generateBulkAssignmentReport() {

		generateData("NEW_DEPLOYMENT", List.of("Circle ID", "Plan Id", "Plan Stages"), UserDetails.getUserDepList());

		generateData("TRAFFIC_SHIFTING", List.of("Circle", "Plan Id", "Ts Status"), UserDetails.getUserDepListForTS());

		generateData("DISMANTLE", List.of("Circle", "PLAN ID", "PLAN STATUS"),
				UserDetails.getUserDepListForDismantle());

	}

	private static void generateData(String report, List<String> columns, List<String> userList) {

		try {
			Path path = Path.of(BASE_PATH + report + ".xlsx");
			Map<String, List<List<String>>> reportMap = new HashMap<String, List<List<String>>>();

			ExcelSheetData data = ExcelOperationUtile.read(path, columns, BulkDetailes.newDeploymentStages());

			for (String user : userList) {

				for (String assignUser : userList) {
					Path export = Path.of(BASE_PATH + report + "//" + user + "_to_" + assignUser + ".xlsx");

					List<List<String>> a = removeDuplicatesByIndex(data.getData(), 2);
					reportMap.put(user + "_to_" + assignUser, a);

					ExcelOperationUtile.write(export, reportColumns,
							prepareData(removeDuplicatesByIndex(data.getData(), 2),
									UserDetails.getAssignDepartment(assignUser),
									UserDetails.getAssignName(assignUser)));
				}
			}

			planStageMapList.add(reportMap);

			log.info(report + " report is generated...");

		} catch (Exception e) {
			// TODO: handle exception
			e.printStackTrace();
		}

	}

	private static List<List<String>> prepareData(List<List<String>> data, String user, String assignUser) {

		List<List<String>> result = new ArrayList<>();

		Set<String> unique = new HashSet<>();

		for (List<String> row : data) {

			if (row == null || row.size() < 2) {
				continue;
			}

			String key = row.get(0) + "|" + row.get(1);

			if (unique.add(key)) {

				List<String> newRow = new ArrayList<>();

				newRow.add(row.get(0)); // CIRCLE
				newRow.add(row.get(1)); // PLAN_ID
				newRow.add(user); // USER
				newRow.add(assignUser); // ASSIGN_USER

				result.add(newRow);
			}
		}

		return result;
	}

	private static List<List<String>> removeDuplicatesByIndex(List<List<String>> data, int index) {

		if (data == null || data.isEmpty()) {
			return new ArrayList<>();
		}

		List<List<String>> result = new ArrayList<>();

		Set<String> uniqueValues = new HashSet<>();

		for (List<String> row : data) {

			if (row == null || index >= row.size()) {
				continue;
			}

			String value = row.get(index);

			// Handle null / empty values
			if (value == null) {
				value = "";
			}

			// Case-insensitive duplicate check
			String normalizedValue = value.trim().toUpperCase();

			if (uniqueValues.add(normalizedValue)) {
				result.add(row);
			}
		}

		return result;
	}
	
	
	
}
