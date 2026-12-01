package com.indigenouscraft.dto;

public record MapSearchBounds(double south, double north, double west, double east) {

    public MapSearchBounds {
        if (!Double.isFinite(south) || !Double.isFinite(north)
                || !Double.isFinite(west) || !Double.isFinite(east)
                || south < -90 || north > 90 || south > north
                || west < -180 || west > 180 || east < -180 || east > 180) {
            throw new IllegalArgumentException("Invalid map bounds.");
        }
    }

    public boolean crossesAntimeridian() {
        return west > east;
    }
}
