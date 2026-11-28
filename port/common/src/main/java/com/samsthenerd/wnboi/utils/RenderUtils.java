package com.samsthenerd.wnboi.utils;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

public class RenderUtils {
    // returns points that make up the outline of an arc.
    // returns numDivisons+1 points
    // angle starts at 0 and goes counter clockwise to 2pi
    // invert will give you a concave arc that still goes counter clockwise
    public static List<Vec3> calcArcPoints(int numDivisions, double radius, double startAngle, double endAngle, boolean invert){
        List<Vec3> points = new ArrayList<Vec3>();
        double angle = startAngle;
        double angleStep = (endAngle - startAngle) / numDivisions;
        Vec3 posCorrection = new Vec3(0, 0, 0); // normally nothing, but if we're inverted we need to correct the position
        if(invert){ // need to start at other side and go clockwise
            angle = endAngle+Math.PI;
            angleStep *= -1;
            posCorrection = new Vec3(radius*(Math.cos(startAngle)-Math.cos(endAngle+Math.PI)), 
                radius*(Math.sin(startAngle)-Math.sin(endAngle+Math.PI)), 0);
        }
        for(int i = 0; i <= numDivisions; i++){
            points.add(new Vec3(radius * Math.cos(angle), radius * Math.sin(angle), 0).add(posCorrection));
            angle += angleStep;
        }
        return points;
    }

    public static List<Vec3> calcArcPoints(int numDivisions, double radius, double startAngle, double endAngle){
        return calcArcPoints(numDivisions, radius, startAngle, endAngle, false);
    }

    // used for the polygon curve type described below
    public static List<Vec3> calcPolyPoints(int numDivisions, double curveRadius, double startAngle, double endAngle, boolean invert){
        Vec3 pointA = new Vec3(curveRadius * Math.cos(startAngle), curveRadius * Math.sin(startAngle), 0);
        Vec3 pointB = new Vec3(curveRadius * Math.cos(endAngle), curveRadius * Math.sin(endAngle), 0);
        Vec3 center = pointB.subtract(pointA).scale(0.5).add(pointA); 
        Vec3 adjA = pointA.subtract(center); 
        double aAngle = Math.atan2(adjA.y, adjA.x);
        double bAngle = aAngle + Math.PI;
        double adjRad = adjA.length();
        // gets points as if they're on a circle centered between our endpoints.
        List<Vec3> polyPoints = calcArcPoints(numDivisions, adjRad, aAngle, bAngle, invert); 
        // all are relative to center so add it back
        for(int i = 0; i < polyPoints.size(); i++){
            polyPoints.set(i, polyPoints.get(i).add(center));
        }
        return polyPoints;

    }

    public static Vec3 calcNormal(Vec3 point){
        return new Vec3(-point.y, point.x, 0);
    }

    public static List<Vec3> calcStroke(List<Vec3> points, double outerStrokeWidth, double innerStrokeWidth){
        List<Vec3> stroke = new ArrayList<Vec3>();
        if(points.size() <= 1){
            return points; // figure this out when we figure out caps
        }
        // store values as we go so that we don't have to recalculate as much
        Vec3 del1 = points.get(1).subtract(points.get(0));
        Vec3 del2 = del1;
        // vars are parts that get multiplied by stroke width
        double AValVar;
        double AValConst;
        double BValVar = Math.sqrt(del2.x*del2.x + del2.y*del2.y);
        double BValConst = del1.y * points.get(0).x - del1.x * points.get(1).y;
        Vec3 p1;
        Vec3 p2 = points.get(0);
        Vec3 p3 = p2;
        boolean isClosed = false;
        for(int i = 0; i < points.size(); i++){
            del1 = del2;
            AValVar = BValVar;
            AValConst = BValConst;
            p1 = p2;
            p2 = p3;
            if(i == points.size() - 1){ // last point 
                if(points.get(0).equals(p3)){ //closed path, get first point
                    p3 = points.get(1);
                    isClosed = true;
                }
            } else { // not last point
                p3 = points.get(i+1);
            }
            del2 = p3.subtract(p2);
            BValVar = Math.sqrt(del2.x*del2.x + del2.y*del2.y);
            BValConst = del2.y * p2.x - del2.x * p2.y;

            double det = del1.x * del2.y - del1.y * del2.x;
            if(det == 0){ // straight line, add halfway points to avoid messing up color somehow
                Vec3 norm;
                if(i == 0){
                    norm = (new Vec3(del2.y, -del2.x,0)).normalize();
                } else {
                    norm = (new Vec3(del1.y, -del1.x,0)).normalize();
                }
                stroke.add(p2.add(norm.scale(outerStrokeWidth)));
                stroke.add(p2.add(norm.scale(-innerStrokeWidth)));
            } else {
                // double AValOuter = AValConst + outerStrokeWidth * AValVar;
                // double AValInner = AValConst - innerStrokeWidth * AValVar;
                // double BValOuter = BValConst + outerStrokeWidth * BValVar;
                // double BValInner = BValConst - innerStrokeWidth * BValVar;
                double AValOuter = AValConst + innerStrokeWidth * AValVar;
                double AValInner = AValConst - outerStrokeWidth * AValVar;
                double BValOuter = BValConst + innerStrokeWidth * BValVar;
                double BValInner = BValConst - outerStrokeWidth * BValVar;
                // get raw values, then we'll scale with stroke width to get the actual points
                double outerX = (BValOuter * del1.x - AValOuter * del2.x) / det;
                double outerY = (BValOuter * del1.y - AValOuter * del2.y) / det;
                stroke.add(new Vec3(outerX, outerY, 0));
                
                double innerX = (BValInner * del1.x - AValInner * del2.x) / det;
                double innerY = (BValInner * del1.y - AValInner * del2.y) / det;
                stroke.add(new Vec3(innerX, innerY, 0));

                if(isClosed){ // add first point again
                    stroke.set(0, (new Vec3(outerX, outerY, 0)));
                    stroke.set(1, new Vec3(innerX, innerY, 0));
                }

                // maybe need to add a thing to override first point if it's closed
            }
        }
        return stroke;
    }

    
    public static int buildCurveOptions(int outerCurve, int innerCurve, boolean invertOuter, boolean invertInner){
        int options = 0;
        options += outerCurve;
        options += outerCurve << 4;
        options += (invertOuter ? 1 : 0) << 8;
        options += (invertInner ? 1 : 0) << 9;

        return options;
    }

    public static int getOuterCurve(int options){
        return options & 0xF;
    }

    public static int getInnerCurve(int options){
        return (options >>> 4) & 0xF;
    }

    public static boolean getInvertOuter(int options){
        return (options >>> 8) % 2 == 1;
    }

    public static boolean getInvertInner(int options){
        return (options >>> 9) % 2 == 1;
    }

    public static int setOuterCurve(int options, int curve){
        return (options & 0xFFF0) + curve;
    }

    public static int setInnerCurve(int options, int curve){
        return (options & 0xFF0F) + (curve << 4);
    }

    public static int setInvertOuter(int options, boolean invert){
        return (options & 0xFEFF) + ((invert ? 1 : 0) << 8);
    }

    public static int setInvertInner(int options, boolean invert){
        return (options & 0xFDFF) + ((invert ? 1 : 0) << 9);
    }


}
