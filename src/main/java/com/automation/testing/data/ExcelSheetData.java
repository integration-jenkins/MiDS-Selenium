package com.automation.testing.data;

import java.util.List;
import java.util.Map;

public class ExcelSheetData {
	
	private String path;
	private Map<String,Integer> columnsMap;
	private List<List<String>> data;
	public String getPath() {
		return path;
	}
	public void setPath(String path) {
		this.path = path;
	}
	public Map<String, Integer> getColumnsMap() {
		return columnsMap;
	}
	public void setColumnsMap(Map<String, Integer> columnsMap) {
		this.columnsMap = columnsMap;
	}
	public List<List<String>> getData() {
		return data;
	}
	public void setData(List<List<String>> data) {
		this.data = data;
	}
	@Override
	public String toString() {
		return "ExcelSheetData [path=" + path + ", columnsMap=" + columnsMap + ", data=" + data + "]";
	}
}
