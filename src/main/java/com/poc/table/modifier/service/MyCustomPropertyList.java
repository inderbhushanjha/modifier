package com.poc.table.modifier.service;

import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.pdmodel.documentinterchange.markedcontent.PDPropertyList;

public class MyCustomPropertyList extends PDPropertyList {
    public MyCustomPropertyList(COSDictionary dict) {
        super(dict); // Call the protected constructor of the superclass
    }
    // Add any custom methods or logic here
}
