package com.automation.testing.utile;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import java.util.LinkedHashMap;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.ZipOutputStream;

import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.automation.testing.data.ExcelSheetData;
import com.automation.testing.validation.BulkAssignmentDataValidation;

// DON'T UPDTAE OR CHNAGE ANY LINE OF CODE----------------------------------->>>>>>>>>>>>>
public class ExcelOperationUtile {

	/*
	 * XLSX File Hierarchy
	 * 
	 * An .xlsx file is actually a ZIP file containing multiple XML files.
	 * 
	 * report.xlsx │ ├── [Content_Types].xml │ ├── _rels/ │ └── .rels │ └── xl/ │
	 * ├── workbook.xml │ ├── _rels/ │ └── workbook.xml.rels │ ├── worksheets/ │ └──
	 * sheet1.xml │ └── sharedStrings.xml
	 * 
	 */

	private static final Logger log = LoggerFactory.getLogger(ExcelOperationUtile.class);

	private static Map<String, Integer> columnIndexMap = new HashMap<>();

	private static List<List<String>> data = new ArrayList<>();

	public Map<String, Integer> getColumnIndexMap() {
		return columnIndexMap;
	}

	public List<List<String>> getData() {
		return data;
	}

	// =====================================================
	// GET VALUE BY COLUMN NAME
	// =====================================================

	public String getValue(int rowIndex, String columnName) {

		Integer columnIndex = columnIndexMap.get(columnName);

		if (columnIndex == null) {
			throw new IllegalArgumentException("Column not found: " + columnName);
		}

		return data.get(rowIndex).get(columnIndex);
	}

	// ---------------------- WRITE
	// ---------------------------------------------------
	public static void write(Path outputPath, List<String> columnNames, List<List<String>> data) throws IOException {

		// -------------------------------------------------
		// Create parent directory if it doesn't exist
		// -------------------------------------------------

		Path parent = outputPath.getParent();

		if (parent != null) {
			Files.createDirectories(parent);
		}

		// -------------------------------------------------
		// Create XLSX file
		// -------------------------------------------------

		try (OutputStream outputStream = Files.newOutputStream(outputPath);

				ZipOutputStream zip = new ZipOutputStream(outputStream)) {

			addEntry(zip, "[Content_Types].xml", contentTypes());
			addEntry(zip, "_rels/.rels", rootRelationships());
			addEntry(zip, "xl/workbook.xml", workbook());
			addEntry(zip, "xl/_rels/workbook.xml.rels", workbookRelationships());
			addEntry(zip, "xl/worksheets/sheet1.xml", worksheet(columnNames, data));
			addEntry(zip, "xl/styles.xml", styles());
		}
	}

	// =====================================================
	// STYLES (required by Apache POI, optional for Excel itself)
	// =====================================================

	private static String styles() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
				    <fonts count="1">
				        <font>
				            <sz val="11"/>
				            <name val="Calibri"/>
				        </font>
				    </fonts>
				    <fills count="1">
				        <fill>
				            <patternFill patternType="none"/>
				        </fill>
				    </fills>
				    <borders count="1">
				        <border>
				            <left/>
				            <right/>
				            <top/>
				            <bottom/>
				            <diagonal/>
				        </border>
				    </borders>
				    <cellStyleXfs count="1">
				        <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
				    </cellStyleXfs>
				    <cellXfs count="1">
				        <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
				    </cellXfs>
				</styleSheet>
				""";
	}

	private static String contentTypes() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
				<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
				<Default Extension="xml" ContentType="application/xml"/>

				<Override PartName="/xl/workbook.xml"
				          ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>

				<Override PartName="/xl/worksheets/sheet1.xml"
				          ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>

				<Override PartName="/xl/styles.xml"
				          ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
				</Types>
				""";
	}

	// =====================================================
	// ADD ZIP ENTRY
	// =====================================================

	private static void addEntry(ZipOutputStream zip, String name, String content) throws IOException {

		ZipEntry entry = new ZipEntry(name);

		zip.putNextEntry(entry);

		zip.write(content.getBytes(StandardCharsets.UTF_8));

		zip.closeEntry();
	}

	// =====================================================
	// WORKSHEET
	// =====================================================

	private static final double COLUMN_WIDTH_INCHES = 3.0; // Change this to 3.0

	private static String createColumnWidths(List<String> columnNames) {
		StringBuilder xml = new StringBuilder();
		xml.append("<cols>");

		// Excel column width conversion
		// 1 inch = 9.5 Excel units (with default Calibri 11pt font)
		double widthInUnits = COLUMN_WIDTH_INCHES * 9.5; // 3.0 * 9.5 = 28.5

		for (int i = 0; i < columnNames.size(); i++) {
			xml.append("<col ").append("min=\"").append(i + 1).append("\" ").append("max=\"").append(i + 1)
					.append("\" ").append("width=\"").append(widthInUnits).append("\" ").append("customWidth=\"1\"/>");
		}

		xml.append("</cols>");
		return xml.toString();
	}

//	private static String worksheet(List<String> columnNames, List<List<String>> data) {
//
//		StringBuilder xml = new StringBuilder();
//
//		xml.append("""
//				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
//				<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
//				<sheetData>
//				""");
//
//		int rowNumber = 1;
//		xml.append(createColumnWidths(columnNames));
//
//		// -------------------------------------------------
//		// Header
//		// -------------------------------------------------
//
//		xml.append("<row r=\"").append(rowNumber).append("\">");
//
//		for (int i = 0; i < columnNames.size(); i++) {
//
//			String column = columnNames.get(i);
//
//			xml.append(cell(i, rowNumber, column));
//		}
//
//		xml.append("</row>");
//
//		rowNumber++;
//
//		// -------------------------------------------------
//		// Data
//		// -------------------------------------------------
//
//		for (List<String> row : data) {
//
//			xml.append("<row r=\"").append(rowNumber).append("\">");
//
//			for (int columnIndex = 0; columnIndex < columnNames.size(); columnIndex++) {
//
//				String value = "";
//
//				if (columnIndex < row.size() && row.get(columnIndex) != null) {
//
//					value = row.get(columnIndex);
//				}
//
//				xml.append(cell(columnIndex, rowNumber, value));
//			}
//
//			xml.append("</row>");
//
//			rowNumber++;
//		}
//
//		xml.append("""
//				</sheetData>
//				</worksheet>
//				""");
//
//		return xml.toString();
//	}

	private static String worksheet(List<String> columnNames, List<List<String>> data) {

		StringBuilder xml = new StringBuilder();

		xml.append("""
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
				""");

		// -------------------------------------------------
		// <cols> MUST come before <sheetData>
		// -------------------------------------------------
		xml.append(createColumnWidths(columnNames));

		xml.append("<sheetData>");

		int rowNumber = 1;

		// -------------------------------------------------
		// Header
		// -------------------------------------------------
		xml.append("<row r=\"").append(rowNumber).append("\">");
		for (int i = 0; i < columnNames.size(); i++) {
			String column = columnNames.get(i);
			xml.append(cell(i, rowNumber, column));
		}
		xml.append("</row>");
		rowNumber++;

		// -------------------------------------------------
		// Data
		// -------------------------------------------------
		for (List<String> row : data) {
			xml.append("<row r=\"").append(rowNumber).append("\">");
			for (int columnIndex = 0; columnIndex < columnNames.size(); columnIndex++) {
				String value = "";
				if (columnIndex < row.size() && row.get(columnIndex) != null) {
					value = row.get(columnIndex);
				}
				xml.append(cell(columnIndex, rowNumber, value));
			}
			xml.append("</row>");
			rowNumber++;
		}

		xml.append("""
				</sheetData>
				</worksheet>
				""");

		return xml.toString();
	}

	// =====================================================
	// CREATE CELL
	// =====================================================

	private static String cell(int columnIndex, int rowNumber, String value) {

		String cellReference = columnName(columnIndex) + rowNumber;

		return "<c r=\"" + cellReference + "\" t=\"inlineStr\">" + "<is><t>" + escapeXml(value) + "</t></is>" + "</c>";
	}

	// =====================================================
	// COLUMN NUMBER -> EXCEL COLUMN
	//
	// 0 -> A
	// 1 -> B
	// 25 -> Z
	// 26 -> AA
	// =====================================================

	private static String columnName(int columnIndex) {

		StringBuilder result = new StringBuilder();

		int index = columnIndex + 1;

		while (index > 0) {

			int remainder = (index - 1) % 26;

			result.append((char) ('A' + remainder));

			index = (index - 1) / 26;
		}

		return result.reverse().toString();
	}

	// =====================================================
	// XML ESCAPE
	// =====================================================

	private static String escapeXml(String value) {

		if (value == null) {
			return "";
		}

		return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&apos;");
	}

	// =====================================================
	// CONTENT TYPES
	// =====================================================

	private static String workbookRelationships() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">

				<Relationship
				    Id="rId1"
				    Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
				    Target="worksheets/sheet1.xml"/>

				<Relationship
				    Id="rId2"
				    Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles"
				    Target="styles.xml"/>

				</Relationships>
				""";
	}

	private static String contentTypes_() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
				    <Default Extension="rels"
				             ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
				    <Default Extension="xml"
				             ContentType="application/xml"/>

				    <Override PartName="/xl/workbook.xml"
				              ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>

				    <Override PartName="/xl/worksheets/sheet1.xml"
				              ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
				</Types>
				""";
	}

	// =====================================================
	// ROOT RELATIONSHIPS
	// =====================================================

	private static String rootRelationships() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">

				    <Relationship
				        Id="rId1"
				        Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument"
				        Target="xl/workbook.xml"/>

				</Relationships>
				""";
	}

	// =====================================================
	// WORKBOOK
	// =====================================================

	private static String workbook() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
				          xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">

				    <sheets>
				        <sheet
				            name="Sheet1"
				            sheetId="1"
				            r:id="rId1"/>
				    </sheets>

				</workbook>
				""";
	}

	// =====================================================
	// WORKBOOK RELATIONSHIPS
	// =====================================================

	private static String workbookRelationships_() {

		return """
				<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
				<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">

				    <Relationship
				        Id="rId1"
				        Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet"
				        Target="worksheets/sheet1.xml"/>

				</Relationships>
				""";
	}

	// ---------------------------- READ
	// ---------------------------------------------------------------------------

	private static final int MAX_PLAN_STAGE_RECORDS = 20;

	/**
	 * Reads an XLSX file using streaming XML parsing.
	 *
	 * @param xlsxPath         Excel file path
	 * @param selectiveColumns Columns that need to be extracted
	 * @param planStages       PLAN_STAGE values that need validation
	 * @return ExcelSheetData
	 */
	public static ExcelSheetData read(Path xlsxPath, List<String> selectiveColumns, List<String> planStages)
			throws Exception {

		long startTime = System.currentTimeMillis();

		ExcelSheetData excelSheetData = new ExcelSheetData();

		Map<String, Integer> columnIndexMap = new LinkedHashMap<>();

		List<List<String>> data = new ArrayList<>();

		log.info("==============================================");
		log.info("Excel reading started");
		log.info("File            : {}", xlsxPath);
		log.info("Selective cols  : {}", selectiveColumns);
		log.info("Plan stages     : {}", planStages);
		log.info("==============================================");

		// ---------------------------------------------------------
		// Validate file
		// ---------------------------------------------------------

		if (xlsxPath == null) {
			throw new IllegalArgumentException("Excel path cannot be null");
		}

		if (!xlsxPath.toFile().exists()) {
			throw new IllegalArgumentException("Excel file does not exist: " + xlsxPath);
		}

		Map<String, Integer> planStageCount = new HashMap<>();

		for (String stage : planStages) {
			if (stage != null && !stage.isBlank()) {
				planStageCount.put(normalizeValue(stage), 0);
			}
		}

		// ---------------------------------------------------------
		// Prepare PLAN_STAGE lookup
		// ---------------------------------------------------------

		Set<String> planStageSet = createPlanStageSet(planStages);

		log.info("Plan stage lookup created. Values={}", planStageSet);

		try (ZipFile zipFile = new ZipFile(xlsxPath.toFile())) {

			// =====================================================
			// 1. READ SHARED STRINGS
			// =====================================================

			log.info("Reading shared strings...");

			List<String> sharedStrings = readSharedStrings(zipFile);

			log.info("Shared strings loaded. Count={}", sharedStrings.size());

			// =====================================================
			// 2. FIND WORKSHEET
			// =====================================================

			ZipEntry sheetEntry = zipFile.getEntry("xl/worksheets/sheet1.xml");

			if (sheetEntry == null) {

				throw new RuntimeException("First worksheet not found");
			}

			log.info("Worksheet found: {}", sheetEntry.getName());

			// =====================================================
			// 3. OPEN STREAM
			// =====================================================

			try (InputStream inputStream = zipFile.getInputStream(sheetEntry)) {

				XMLStreamReader reader = createXMLReader(inputStream);

				boolean headerProcessed = false;

				int totalRows = 0;
				int processedRows = 0;
				int selectedRows = 0;
				int planStageMatchedRows = 0;

				// -------------------------------------------------
				// These indexes are resolved ONLY ONCE
				// -------------------------------------------------

				Map<String, Integer> requiredColumnIndexes = new LinkedHashMap<>();

				int planStageColumnIndex = -1;

				// =================================================
				// 4. STREAM THROUGH EXCEL
				// =================================================

				while (reader.hasNext()) {

					int event = reader.next();

					// ------------------------------------------------
					// ROW START
					// ------------------------------------------------

					if (event == XMLStreamConstants.START_ELEMENT && "row".equals(reader.getLocalName())) {

						List<String> row = readRow(reader, sharedStrings);

						totalRows++;

						// =================================================
						// HEADER
						// =================================================

						if (!headerProcessed) {

							log.info("Processing Excel header...");

							buildColumnIndexMap(row, columnIndexMap);

							log.info("Total columns found={}", columnIndexMap.size());

							log.info("Columns={}", columnIndexMap);

							// ---------------------------------------------
							// Resolve selective columns ONCE
							// ---------------------------------------------

							requiredColumnIndexes = getRequiredColumnIndexes(selectiveColumns, columnIndexMap);

							log.info("Required columns={}", requiredColumnIndexes);

							// ---------------------------------------------
							// Find PLAN_STAGE column
							// ---------------------------------------------

							Integer planIndex = findColumnIgnoreCase(columnIndexMap, "PLAN_STAGE");

							if (planIndex != null) {

								planStageColumnIndex = planIndex;

								log.info("PLAN_STAGE column found. Index={}", planStageColumnIndex);

							} else {

								log.warn("PLAN_STAGE column not found");
							}

							// ---------------------------------------------
							// Store required column map
							// ---------------------------------------------

							excelSheetData.setColumnsMap(requiredColumnIndexes);

							headerProcessed = true;

							continue;
						}

						// =================================================
						// DATA ROW
						// =================================================

						processedRows++;

						// -------------------------------------------------
						// 1. SELECTIVE COLUMN DATA
						// -------------------------------------------------

						if (!requiredColumnIndexes.isEmpty()) {

							List<String> selectedRow = extractSelectedColumns(row, requiredColumnIndexes);

							data.add(selectedRow);

							selectedRows++;
						}

						// -------------------------------------------------
						// 2. PLAN_STAGE VALIDATION
						// -------------------------------------------------

						if (planStageColumnIndex >= 0 && planStageMatchedRows < MAX_PLAN_STAGE_RECORDS
								&& !planStageSet.isEmpty()) {

							String planStage = getValue(row, planStageColumnIndex);

							if (planStageSet.contains(normalizeValue(planStage))) {

								int currentCount = planStageCount.get(planStage);

								if (currentCount < MAX_PLAN_STAGE_RECORDS) {

									planStageCount.put(planStage, currentCount + 1);
								}

								/*
								 * If you want to store the PLAN_STAGE matching records separately, add them
								 * here.
								 *
								 * For now, the selected columns are already stored in 'data'.
								 */
							}
						}

						// -------------------------------------------------
						// Progress log
						// -------------------------------------------------

						if (processedRows % 10_000 == 0) {

							log.info("Excel processing progress: " + "processedRows={}, " + "selectedRows={}, "
									+ "planStageMatches={}", processedRows, selectedRows, planStageMatchedRows);
						}
					}
				}

				reader.close();

				log.info("Excel streaming completed. " + "TotalRows={}, " + "ProcessedRows={}, " + "SelectedRows={}, "
						+ "PlanStageMatches={}", totalRows, processedRows, selectedRows, planStageMatchedRows);
			}
		}

		// =========================================================
		// 5. SET RESULT
		// =========================================================

		excelSheetData.setData(data);

		long timeTaken = System.currentTimeMillis() - startTime;

		log.info("Excel reading completed successfully. " + "RowsStored={}, Time={} ms", data.size(), timeTaken);

		log.info("==============================================");

		return excelSheetData;
	}

	// =============================================================
	// READ ONE ROW
	// =============================================================

	private static List<String> readRow(XMLStreamReader reader, List<String> sharedStrings) throws Exception {

		List<String> rowData = new ArrayList<>();

		while (reader.hasNext()) {

			int event = reader.next();

			// -----------------------------------------------------
			// CELL START
			// -----------------------------------------------------

			if (event == XMLStreamConstants.START_ELEMENT && "c".equals(reader.getLocalName())) {

				String reference = reader.getAttributeValue(null, "r");

				String type = reader.getAttributeValue(null, "t");

				int columnIndex = getColumnIndexFromReference(reference);

				String value = readCellValue(reader, type, sharedStrings);

				if (columnIndex < 0) {
					continue;
				}

				// -------------------------------------------------
				// Fill missing cells
				// -------------------------------------------------

				while (rowData.size() <= columnIndex) {

					rowData.add("");
				}

				rowData.set(columnIndex, value);
			}

			// -----------------------------------------------------
			// ROW END
			// -----------------------------------------------------

			if (event == XMLStreamConstants.END_ELEMENT && "row".equals(reader.getLocalName())) {

				break;
			}
		}

		return rowData;
	}

	// =============================================================
	// READ CELL VALUE
	// =============================================================

	private static String readCellValue(XMLStreamReader reader, String type, List<String> sharedStrings)
			throws Exception {

		String value = "";

		while (reader.hasNext()) {

			int event = reader.next();

			// -----------------------------------------------------
			// <v>VALUE</v>
			// -----------------------------------------------------

			if (event == XMLStreamConstants.START_ELEMENT && "v".equals(reader.getLocalName())) {

				value = reader.getElementText();
			}

			// -----------------------------------------------------
			// Inline string <t>TEXT</t>
			// -----------------------------------------------------

			else if (event == XMLStreamConstants.START_ELEMENT && "t".equals(reader.getLocalName())) {

				value = reader.getElementText();
			}

			// -----------------------------------------------------
			// CELL END
			// -----------------------------------------------------

			else if (event == XMLStreamConstants.END_ELEMENT && "c".equals(reader.getLocalName())) {

				break;
			}
		}

		// =========================================================
		// SHARED STRING
		// =========================================================

		if ("s".equals(type) && !value.isEmpty()) {

			try {

				int index = Integer.parseInt(value);

				if (index >= 0 && index < sharedStrings.size()) {

					return sharedStrings.get(index);
				}

			} catch (NumberFormatException e) {

				log.warn("Invalid shared string index: {}", value);
			}

			return "";
		}

		return value;
	}

	// =============================================================
	// BUILD COLUMN MAP
	// =============================================================

	private static void buildColumnIndexMap(List<String> header, Map<String, Integer> columnIndexMap) {

		for (int i = 0; i < header.size(); i++) {

			String columnName = header.get(i);

			if (columnName == null || columnName.isBlank()) {

				continue;
			}

			columnName = columnName.trim();

			columnIndexMap.put(columnName, i);
		}
	}

	// =============================================================
	// GET REQUIRED COLUMN INDEXES
	// =============================================================

	private static Map<String, Integer> getRequiredColumnIndexes(List<String> selectiveColumns,
			Map<String, Integer> columnIndexMap) {

		Map<String, Integer> result = new LinkedHashMap<>();

		if (selectiveColumns == null || selectiveColumns.isEmpty()) {

			log.info("No selective columns provided");

			return result;
		}

		for (String column : selectiveColumns) {

			if (column == null || column.isBlank()) {

				continue;
			}

			String requestedColumn = column.trim();

			Integer index = findColumnIgnoreCase(columnIndexMap, requestedColumn);

			if (index != null) {

				result.put(requestedColumn, index);

			} else {

				log.warn("Requested column not found: {}", requestedColumn);
			}
		}

		return result;
	}

	// =============================================================
	// FIND COLUMN IGNORE CASE
	// =============================================================

	public static Integer findColumnIgnoreCase(Map<String, Integer> columnMap, String columnName) {

		if (columnMap == null || columnName == null) {

			return null;
		}

		String target = columnName.trim();

		for (Map.Entry<String, Integer> entry : columnMap.entrySet()) {

			if (entry.getKey().equalsIgnoreCase(target)) {

				return entry.getValue();
			}
		}

		return null;
	}

	// =============================================================
	// EXTRACT ONLY REQUIRED COLUMNS
	// =============================================================

	private static List<String> extractSelectedColumns(List<String> row, Map<String, Integer> requiredColumnIndexes) {

		List<String> selectedRow = new ArrayList<>(requiredColumnIndexes.size());

		for (Integer index : requiredColumnIndexes.values()) {

			if (index != null && index >= 0 && index < row.size()) {

				selectedRow.add(row.get(index));

			} else {

				selectedRow.add("");
			}
		}

		return selectedRow;
	}

	// =============================================================
	// GET VALUE FROM ROW
	// =============================================================

	private static String getValue(List<String> row, int columnIndex) {

		if (row == null || columnIndex < 0 || columnIndex >= row.size()) {

			return "";
		}

		return row.get(columnIndex);
	}

	// =============================================================
	// CREATE PLAN STAGE SET
	// =============================================================

	private static Set<String> createPlanStageSet(List<String> planStages) {

		Set<String> result = new HashSet<>();

		if (planStages == null || planStages.isEmpty()) {

			return result;
		}

		for (String stage : planStages) {

			if (stage == null || stage.isBlank()) {

				continue;
			}

			result.add(normalizeValue(stage));
		}

		return result;
	}

	// =============================================================
	// NORMALIZE VALUE
	// =============================================================

	public static String normalizeValue(String value) {

		if (value == null) {
			return "";
		}

		return value.trim().toUpperCase();
	}

	// =============================================================
	// CREATE XML STREAM READER
	// =============================================================

	private static XMLStreamReader createXMLReader(InputStream inputStream) throws Exception {

		XMLInputFactory factory = XMLInputFactory.newFactory();

		// Disable DTD
		try {

			factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);

		} catch (IllegalArgumentException ignored) {
			// Some implementations may not support this.
		}

		// Disable external entities
		try {

			factory.setProperty("javax.xml.stream.isSupportingExternalEntities", false);

		} catch (IllegalArgumentException ignored) {
			// Some implementations may not support this.
		}

		return factory.createXMLStreamReader(inputStream);
	}

	// =============================================================
	// READ SHARED STRINGS
	// =============================================================

	private static List<String> readSharedStrings(ZipFile zipFile) throws Exception {

		List<String> sharedStrings = new ArrayList<>();

		ZipEntry entry = zipFile.getEntry("xl/sharedStrings.xml");

		// ---------------------------------------------------------
		// sharedStrings.xml may not exist
		// ---------------------------------------------------------

		if (entry == null) {

			log.info("sharedStrings.xml not found. " + "Excel may use inline strings.");

			return sharedStrings;
		}

		log.info("Reading sharedStrings.xml...");

		try (InputStream inputStream = zipFile.getInputStream(entry)) {

			XMLStreamReader reader = createXMLReader(inputStream);

			StringBuilder text = new StringBuilder();

			boolean insideString = false;

			while (reader.hasNext()) {

				int event = reader.next();

				// -------------------------------------------------
				// Start <si>
				// -------------------------------------------------

				if (event == XMLStreamConstants.START_ELEMENT && "si".equals(reader.getLocalName())) {

					text.setLength(0);

					insideString = true;
				}

				// -------------------------------------------------
				// Text
				// -------------------------------------------------

				else if (insideString && event == XMLStreamConstants.CHARACTERS) {

					text.append(reader.getText());
				}

				// -------------------------------------------------
				// End <si>
				// -------------------------------------------------

				else if (event == XMLStreamConstants.END_ELEMENT && "si".equals(reader.getLocalName())) {

					sharedStrings.add(text.toString());

					insideString = false;
				}
			}

			reader.close();
		}

		log.info("sharedStrings.xml completed. Count={}", sharedStrings.size());

		return sharedStrings;
	}

	// =============================================================
	// EXCEL COLUMN REFERENCE -> INDEX
	// =============================================================

	private static int getColumnIndexFromReference(String reference) {

		if (reference == null || reference.isEmpty()) {

			return -1;
		}

		int columnIndex = 0;

		for (int i = 0; i < reference.length(); i++) {

			char ch = reference.charAt(i);

			// -----------------------------------------------------
			// Stop when row number starts
			// -----------------------------------------------------

			if (!Character.isLetter(ch)) {
				break;
			}

			columnIndex = columnIndex * 26 + (Character.toUpperCase(ch) - 'A' + 1);
		}

		return columnIndex - 1;
	}

}
