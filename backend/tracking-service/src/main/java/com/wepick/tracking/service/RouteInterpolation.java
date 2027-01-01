package com.wepick.tracking.service;
import com.wepick.tracking.dto.SimulationRequest;
import com.wepick.tracking.dto.LocationRequest;

public final class RouteInterpolation {
    private RouteInterpolation(){}
    public static LocationRequest point(SimulationRequest route,int index) {
        if(index<0 || index>=route.steps() || route.steps()<2) throw new IllegalArgumentException("Invalid step");
        double fraction=(double)index/(route.steps()-1);
        double lat=route.start().latitude()+(route.end().latitude()-route.start().latitude())*fraction;
        double lon=route.start().longitude()+(route.end().longitude()-route.start().longitude())*fraction;
        return new LocationRequest(lat,lon);
    }
}
