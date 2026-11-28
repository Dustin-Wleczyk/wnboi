package com.samsthenerd.wnboi.utils;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

public final class WheelMesh {
    public record Point(Vec3 pos, int color) {}

    private static Submitter submitter;

    private WheelMesh() {}

    public static void setSubmitter(Submitter renderer) {
        submitter = java.util.Objects.requireNonNull(renderer);
    }

    @FunctionalInterface
    public interface Submitter {
        void submit(GuiGraphicsExtractor graphics, List<Point> triangles, Matrix3x2f pose, ScreenRectangle bounds);
    }

    public static void submitStrip(GuiGraphicsExtractor graphics, List<Point> strip) {
        if (strip.size() < 3) return;
        var triangles = new ArrayList<Point>((strip.size() - 2) * 3);
        for (int i = 2; i < strip.size(); i++) {
            triangles.add(strip.get(i-2));
            triangles.add(strip.get(i-1));
            triangles.add(strip.get(i));
        }
        var pose = new Matrix3x2f(graphics.pose());
        float left = Float.POSITIVE_INFINITY, top = left, right = Float.NEGATIVE_INFINITY, bottom = right;
        var position = new Vector2f();
        for (Point vertex : strip) {
            pose.transformPosition((float)vertex.pos.x, (float)vertex.pos.y, position);
            left = Math.min(left, position.x);
            top = Math.min(top, position.y);
            right = Math.max(right, position.x);
            bottom = Math.max(bottom, position.y);
        }
        int x = (int)Math.floor(left), y = (int)Math.floor(top);
        var bounds = new ScreenRectangle(x, y, Math.max(1, (int)Math.ceil(right) - x),
            Math.max(1, (int)Math.ceil(bottom) - y));
        submitter.submit(graphics, triangles, pose, bounds);
    }
}
