package com.poc.table.modifier.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import technology.tabula.RectangularTextContainer;

import java.awt.geom.Rectangle2D;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CellLocation {
    private int page;
    private RectangularTextContainer cell;
}