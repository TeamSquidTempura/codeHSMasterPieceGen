package net.logiench;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Random;

import javax.imageio.ImageIO;

import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.MultiPoint;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.triangulate.DelaunayTriangulationBuilder;

public class Main {

    public static void main(String[] args) throws IOException {
        //URL class is deprecated since java20, so I might have to change it to smt else
        BufferedImage img;
        int randRep;
        if (args.length == 2) {
            img = ImageIO.read(new URL(args[0]));
            randRep = Integer.parseInt(args[1]);
        } else {
            System.out.println("Usage: java -jar <jarFile> <img path URL> <accuracy: 70000 for optimal result>");
            return;
        }
//        BufferedImage img = ImageIO.read(new URL("https://codehs.com/uploads/03b48f7b798302e839ebdb379fb435c4"));
        int width = img.getWidth();
        int height = img.getHeight();

        //@todo Coordinate class has to be changed to Point in order to fix all deprecated methods
        ArrayList<Coordinate> points = new ArrayList<>();
        Random rand = new Random();
        //70000 is a maximum due to GitHub's max file size
        for (int i = 0; i < randRep; i++) points.add(new Coordinate(rand.nextInt(width), rand.nextInt(height)));

        points.add(new Coordinate(0, 0));
        points.add(new Coordinate(width - 1, 0));
        points.add(new Coordinate(0, height - 1));
        points.add(new Coordinate(width - 1, height - 1));

        DelaunayTriangulationBuilder builder = new DelaunayTriangulationBuilder();
        GeometryFactory gf = new GeometryFactory();
        //deprecated API usage: GeometryFactory#createMultiPoint();
        MultiPoint mp = gf.createMultiPoint(points.toArray(new Coordinate[0]));
        builder.setSites(mp);
        Geometry trianglesGeom = builder.getTriangles(gf);

        ArrayList<String> jsCode = new ArrayList<>();
        int polyIndex = 0;

        for (int t = 0; t < trianglesGeom.getNumGeometries(); t++) {
            Polygon tri = (Polygon) trianglesGeom.getGeometryN(t);
            Coordinate[] coords = tri.getCoordinates();

            double cx = 0, cy = 0;
            for (int j = 0; j < coords.length - 1; j++) {
//                cx += coords[j].x;
                cy += coords[j].y;
            }
            int vertexCount = coords.length - 1;
            cx /= vertexCount;
            cy /= vertexCount;


            Color color = new Color(img.getRGB(Math.min((int) cx, width - 1), Math.min((int) cy, height - 1)));

            StringBuilder poly = new StringBuilder();
            poly.append(String.format("let p%d = new Polygon();\n", polyIndex));
            for (int j = 0; j < coords.length - 1; j++) {
                Coordinate c = coords[j];
                poly.append(String.format("p%d.addPoint(%.3f * x , %.3f * y);\n",
                        polyIndex, c.x / width, c.y / height));
            }
            poly.append(String.format("p%d.setColor(\"%s\");\n", polyIndex, String.format("#%02x%02x%02x", color.getRed(), color.getGreen(), color.getBlue())));
            poly.append(String.format("add(p%d);\n\n", polyIndex));

            jsCode.add(poly.toString());
            polyIndex++;
        }

        FileWriter writer = new FileWriter("polygons.js");
        for (String s : jsCode) {
            writer.write(s);
        }
        writer.close();

        System.out.println("generated with " + jsCode.size() + " polygons");
    }
}
