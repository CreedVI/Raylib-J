package com.raylib.java.shapes;

import com.raylib.java.Raylib;
import com.raylib.java.structs.*;
import org.jetbrains.annotations.Contract;

import static com.raylib.java.Config.SUPPORT_QUADS_DRAW_MODE;
import static com.raylib.java.Config.SUPPORT_SPLINE_MITERS;
import static com.raylib.java.raymath.Raymath.*;
import static com.raylib.java.rlgl.RLGL.*;

public class rShapes {

    /**********************************************************************************************
     *
     *   rshapes - Basic functions to draw 2d shapes and check collisions
     *
     *   ADDITIONAL NOTES:
     *       Shapes can be draw using 3 types of primitives: LINES, TRIANGLES and QUADS
     *       Some functions implement two drawing options: TRIANGLES and QUADS, by default QUADS
     *       are used but TRIANGLES can be selected with by turning SUPPORT_QUADS_DRAW_MODE to 0
     *
     *
     *       Some functions define texture coordinates (rlTexCoord2f()) for the shapes and use a
     *       user-provided texture with SetShapesTexture(), the pourpouse of this implementation
     *       is allowing to reduce draw calls when combined with a texture-atlas.
     *
     *       By default, raylib sets the default texture and rectangle at InitWindow()[rcore] to one
     *       white character of default font [rtext], this way, raylib text and shapes can be draw with
     *       a single draw call and it also allows users to configure it the same way with their own fonts.
     *
     *   CONFIGURATION:
     *       #define SUPPORT_MODULE_RSHAPES
     *           rshapes module is included in the build
     *
     *       #define SUPPORT_QUADS_DRAW_MODE
     *           Use QUADS instead of TRIANGLES for drawing when possible. Lines-based shapes still use LINES
     *
     *
     *   LICENSE: zlib/libpng
     *
     *   Copyright (c) 2013-2023 Ramon Santamaria (@raysan5)
     *
     *   This software is provided "as-is", without any express or implied warranty. In no event
     *   will the authors be held liable for any damages arising from the use of this software.
     *
     *   Permission is granted to anyone to use this software for any purpose, including commercial
     *   applications, and to alter it and redistribute it freely, subject to the following restrictions:
     *
     *     1. The origin of this software must not be misrepresented; you must not claim that you
     *     wrote the original software. If you use this software in a product, an acknowledgment
     *     in the product documentation would be appreciated but is not required.
     *
     *     2. Altered source versions must be plainly marked as such, and must not be misrepresented
     *     as being the original software.
     *
     *     3. This notice may not be removed or altered from any source distribution.
     *
     */

    /**
     * Error rate to calculate how many segments we need to draw a smooth circle,
     * @see <a href="https://stackoverflow.com/a/2244088">https://stackoverflow.com/a/2244088</a>
     */
    final static float SMOOTH_CIRCLE_ERROR_RATE = 0.5f;

    /**
     * Bezier line divisions
     */
    int SPLINE_SEGMENT_DIVISIONS = 24;

    /**
     * Texture used on rShapes drawing (white pixel loaded by rlgl)
     */
    private Texture2D texShapes;
    /**
     * Texture source rectangle used on rShapes drawing
     */
    private Rectangle texShapesRec;

    private final Raylib context;

    //----------------------------------------------------------------------------------
    // Module Functions Definition
    //----------------------------------------------------------------------------------

    /**
     * Initialise rShapes module
     * @param context
     */
    public rShapes(Raylib context) {
        this.context = context;
    }

    /** Set texture and rectangle to be used on rShapes drawing
     * NOTE: It can be useful when using basic rShapes and one single font,
     * defining a font char white rectangle would allow drawing everything in a single draw call
     *
     * @param texture New default shape texture
     * @param rec Defined area of default texture
     */
    public void SetShapesTexture(Texture2D texture, Rectangle rec) {
        // Reset texture to default pixel if required
        // WARNING: Shapes texture should be probably better validated,
        // it can break the rendering of all shapes if misused
        if ((texture.id == 0) || (rec.width == 0) || (rec.height == 0)) {
            texShapes = new Texture2D(1, 1, 1, 1, rlPixelFormat.PIXELFORMAT_UNCOMPRESSED_R8G8B8A8);
            texShapesRec = new Rectangle(0.0f, 0.0f, 1.0f, 1.0f);
        }
        else {
            texShapes = texture;
            texShapesRec = rec;
        }
    }

    /**
     * Get texture that is used for shapes drawing
     * @return shapes texture
     */
    public Texture2D GetShapesTexture() {
        return texShapes;
    }

    /**
     * Get texture source rectangle that is used for shapes drawing
     * @return Bounding rectangle for shapes texture
     */
    public Rectangle GetShapesTextureRectangle() {
        return texShapesRec;
    }

    /**
     * Draw a pixel
     *
     * @param posX  X coordinate of pixel
     * @param posY  Y coordinate of pixel
     * @param color Color to draw pixel
     */
    public void DrawPixel(int posX, int posY, Color color) {
        DrawPixelV(new Vector2(posX, posY), color);
    }

    /**
     * Draw a pixel (Vector version)
     *
     * @param position X, Y position of pixel
     * @param color    Color to draw pixel
     */
    public void DrawPixelV(Vector2 position, Color color) {
        if (SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlNormal3f(0.0f, 0.0f, 1.0f);
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
            context.rlgl.rlVertex2f(position.x, position.y);

            context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
            context.rlgl.rlVertex2f(position.x, position.y + 1);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
            context.rlgl.rlVertex2f(position.x + 1, position.y + 1);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
            context.rlgl.rlVertex2f(position.x + 1, position.y);

            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlVertex2f(position.x, position.y);
            context.rlgl.rlVertex2f(position.x, position.y + 1);
            context.rlgl.rlVertex2f(position.x + 1, position.y);

            context.rlgl.rlVertex2f(position.x + 1, position.y);
            context.rlgl.rlVertex2f(position.x, position.y + 1);
            context.rlgl.rlVertex2f(position.x + 1, position.y + 1);

            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a line using gl lines
     *
     * @param startPosX X position to begin drawing line
     * @param startPosY Y position to begin drawing line
     * @param endPosX   X position to end drawing line
     * @param endPosY   Y position to end drawing line
     * @param color     color to draw line
     */
    public void DrawLine(int startPosX, int startPosY, int endPosX, int endPosY, Color color) {
        context.rlgl.rlBegin(RL_LINES);
        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
        context.rlgl.rlVertex2i(startPosX, startPosY);
        context.rlgl.rlVertex2i(endPosX, endPosY);
        context.rlgl.rlEnd();
    }

    /**
     * Draw a line using gl lines
     *
     * @param startPos X, Y position to begin drawing line
     * @param endPos   X, Y position to end drawing line
     * @param color    color to draw line
     */
    public void DrawLineV(Vector2 startPos, Vector2 endPos, Color color) {
        context.rlgl.rlBegin(RL_LINES);

        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
        context.rlgl.rlVertex2f(startPos.x, startPos.y);
        context.rlgl.rlVertex2f(endPos.x, endPos.y);

        context.rlgl.rlEnd();
    }

    /**
     * Draw a line defining thickness
     *
     * @param startPos X, Y position to begin drawing line
     * @param endPos   X, Y position to end drawing line
     * @param thick    thickness of the line
     * @param color    color to draw the line
     */
    public void DrawLineEx(Vector2 startPos, Vector2 endPos, float thick, Color color) {
        Vector2 delta = new Vector2(endPos.x - startPos.x, endPos.y - startPos.y);
        float length = (float) Math.sqrt(delta.x*delta.x + delta.y*delta.y);

        if ((length > 0) && (thick > 0)) {
            float scale = thick/(2*length);

            Vector2 radius = new Vector2(-scale*delta.y, scale*delta.x);
            Vector2[] strip = {
                new Vector2(startPos.x - radius.x, startPos.y - radius.y),
                new Vector2(startPos.x + radius.x, startPos.y + radius.y),
                new Vector2(endPos.x - radius.x, endPos.y - radius.y),
                new Vector2(endPos.x + radius.x, endPos.y + radius.y)
            };

            DrawTriangleStrip(strip , color);
        }
    }

    /**
     * Draw lines sequence (using gl lines)
     * @param points Array of X, Y points to draw lines
     * @param color color to draw lines
     */
    public void DrawLineStrip(Vector2[] points, Color color) {
        if (points.length < 2) {
            return;
        }

        context.rlgl.rlBegin(RL_LINES);

        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
        for (int i = 0; i < points.length - 1; i++) {
            context.rlgl.rlVertex2f(points[i].x, points[i].y);
            context.rlgl.rlVertex2f(points[i + 1].x, points[i + 1].y);
        }
        context.rlgl.rlEnd();
    }

    /**
     *  Draw line using cubic-bezier spline, in-out interpolation, no control points
     * @param startPos X, Y position to begin drawing line
     * @param endPos X, Y position to end drawing line
     * @param thick thickness of the line
     * @param color color to draw the line
     */
    public void DrawLineBezier(Vector2 startPos, Vector2 endPos, float thick, Color color) {
        Vector2 previous = new Vector2(startPos.x, startPos.y);
        Vector2 current = new Vector2();

        Vector2[] points = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];
        for (int i = 0; i < points.length; i++) {
            points[i] = new Vector2();
        }

        for (int i = 1; i <= SPLINE_SEGMENT_DIVISIONS; i++) {
            // Cubic easing in-out
            // NOTE: Easing is calculated only for y position value
            current.y = EaseCubicInOut(i, startPos.y, endPos.y - startPos.y, SPLINE_SEGMENT_DIVISIONS);
            current.x = previous.x + (endPos.x - startPos.x)/SPLINE_SEGMENT_DIVISIONS;

            float dy = current.y - previous.y;
            float dx = current.x - previous.x;
            float size = (float) (0.5f*thick/Math.sqrt(dx*dx+dy*dy));

            if (i == 1) {
                points[0].x = previous.x + dy*size;
                points[0].y = previous.y - dx*size;
                points[1].x = previous.x - dy*size;
                points[1].y = previous.y + dx*size;
            }

            points[2*i + 1].x = current.x - dy*size;
            points[2*i + 1].y = current.y + dx*size;
            points[2*i].x = current.x + dy*size;
            points[2*i].y = current.y - dx*size;

            previous.x = current.x;
            previous.y = current.y;
        }

        DrawTriangleStrip(points, color);
    }

    // Draw a dashed line
    public void DrawLineDashed(Vector2 startPos, Vector2 endPos, int dashSize, int spaceSize, Color color) {
        // Calculate the vector and length of the line
        float dx = endPos.x - startPos.x;
        float dy = endPos.y - startPos.y;
        float lineLength = (float) Math.sqrt(dx*dx + dy*dy);

        // If the line is too short for dashing or dash size is invalid, draw a solid thick line
        if ((lineLength < (dashSize + spaceSize)) || (dashSize <= 0)) {
            DrawLineV(startPos, endPos, color);
            return;
        }

        // Calculate the normalized direction vector of the line
        float invLineLength = 1.0f/lineLength;
        float dirX = dx*invLineLength;
        float dirY = dy*invLineLength;

        Vector2 currentPos = startPos;
        float distanceTraveled = 0;

        context.rlgl.rlBegin(RL_LINES);
        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

        while (distanceTraveled < lineLength) {
            // Calculate the end of the current dash
            float dashEndDist = distanceTraveled + dashSize;
            if (dashEndDist > lineLength) {
                dashEndDist = lineLength;
            }

            Vector2 dashEndPos = new Vector2(startPos.x + dashEndDist*dirX, startPos.y + dashEndDist*dirY);

            // Draw the dash segment
            context.rlgl.rlVertex2f(currentPos.x, currentPos.y);
            context.rlgl.rlVertex2f(dashEndPos.x, dashEndPos.y);

            // Update the distance traveled and move the current position for the next dash
            distanceTraveled = dashEndDist + spaceSize;
            currentPos.x = startPos.x + distanceTraveled*dirX;
            currentPos.y = startPos.y + distanceTraveled*dirY;
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw a triangle
     * NOTE: Vertex must be provided in counter-clockwise order
     *
     * @param v1    X,Y coordinate (top vertex)
     * @param v2    X,Y coordinate (left vertex)
     * @param v3    X,Y coordinate (right vertex)
     * @param color color to draw triangle
     */
    public void DrawTriangle(Vector2 v1, Vector2 v2, Vector2 v3, Color color) {

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlNormal3f(0.0f, 0.0f, 1.0f);
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v1.x, v1.y);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v2.x, v2.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v2.x, v2.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v3.x, v3.y);

            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else{
            context.rlgl.rlCheckRenderBatchLimit(3);

            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(v1.x, v1.y);
            context.rlgl.rlVertex2f(v2.x, v2.y);
            context.rlgl.rlVertex2f(v3.x, v3.y);

            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a triangle using lines
     * NOTE: Vertex must be provided in counter-clockwise order
     *
     * @param v1    X,Y coordinate (top vertex)
     * @param v2    X,Y coordinate (left vertex)
     * @param v3    X,Y coordinate (right vertex)
     * @param color color to draw triangle
     */
    public void DrawTriangleLines(Vector2 v1, Vector2 v2, Vector2 v3, Color color) {
        context.rlgl.rlCheckRenderBatchLimit(6);

        context.rlgl.rlBegin(RL_LINES);
        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
        context.rlgl.rlVertex2f(v1.x, v1.y);
        context.rlgl.rlVertex2f(v2.x, v2.y);

        context.rlgl.rlVertex2f(v2.x, v2.y);
        context.rlgl.rlVertex2f(v3.x, v3.y);

        context.rlgl.rlVertex2f(v3.x, v3.y);
        context.rlgl.rlVertex2f(v1.x, v1.y);
        context.rlgl.rlEnd();
    }


    //
    //

    /**
     * Draw a triangle using lines with thickness <br/>
     * NOTE: Vertex must be provided in counter-clockwise order
     *
     * @param v1    X,Y coordinate (top vertex)
     * @param v2    X,Y coordinate (left vertex)
     * @param v3    X,Y coordinate (right vertex)
     * @param thick thickness of lines
     * @param color   color to draw triangle
     */
    public void DrawTriangleLinesEx(Vector2 v1, Vector2 v2, Vector2 v3, float thick, Color color) {
        /*
        A sketch to make things simpler

        The exterior points are v1-3, the interior points are v4-6, and the exterior edges are e1-3

                 v1
                 /\
                /v4\
               //  \\
              //    \\
          e3 //      \\ e2
            //        \\
           //          \\
          //v5        v6\\
         v2==============v3
                 e1
        */

        Vector2 e1 = new Vector2(v2.x - v3.x, v2.y - v3.y);
        Vector2 e2 = new Vector2(v3.x - v1.x, v3.y - v1.y);
        Vector2 e3 = new Vector2(v1.x - v2.x, v1.y - v2.y);

        float e1Length = (float) Math.sqrt(e1.x*e1.x + e1.y*e1.y);
        float e2Length = (float) Math.sqrt(e2.x*e2.x + e2.y*e2.y);
        float e3Length = (float) Math.sqrt(e3.x*e3.x + e3.y*e3.y);

        float perimeter = e1Length + e2Length + e3Length;
        float semiperimeter = perimeter/2.0f;

        // The incenter of a triangle is equidistant from each edge, which is useful for drawing a nice looking outline
        Vector2 incenter = new Vector2(
                (e1Length*v1.x + e2Length*v2.x + e3Length*v3.x)/perimeter,
                (e1Length*v1.y + e2Length*v2.y + e3Length*v3.y)/perimeter
        );

        // The inradius of a triangle is the radius of the biggest circle that can fit inside of said triangle
        // That circle is also centered on the incenter
        float inradius = (float) Math.sqrt(((semiperimeter - e1Length)*(semiperimeter - e2Length)*(semiperimeter - e3Length))/semiperimeter);

        // The triangle (v1, v2, v3) will be scaled by this to get (v4, v5, v6)
        float scale = 1.0f - thick/inradius;

        // Just a filled-in triangle
        if (scale <= 0.0f) {
            DrawTriangle(v1, v2, v3, color);
            return;
        }

        // In order for the scaling to be correct, the incenter has to be at the origin (0, 0) when scaling
        Vector2 v4 = new Vector2(incenter.x + (v1.x - incenter.x)*scale, incenter.y + (v1.y - incenter.y)*scale);
        Vector2 v5 = new Vector2(incenter.x + (v2.x - incenter.x)*scale, incenter.y + (v2.y - incenter.y)*scale);
        Vector2 v6 = new Vector2(incenter.x + (v3.x - incenter.x)*scale, incenter.y + (v3.y - incenter.y)*scale);

        // Swap the vertices so the winding order is correct
        if (thick < 0.0f) {
            Vector2 temp = v1;
            v1 = v4;
            v4 = temp;

            temp = v2;
            v2 = v5;
            v5 = temp;

            temp = v3;
            v3 = v6;
            v6 = temp;
        }

        if (SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            // Edge 3
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v1.x, v1.y);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v2.x, v2.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v5.x, v5.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v4.x, v4.y);

            // Edge 1
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v2.x, v2.y);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v3.x, v3.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v6.x, v6.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v5.x, v5.y);

            // Edge 2
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v3.x, v3.y);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v1.x, v1.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(v4.x, v4.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(v6.x, v6.y);

            context.rlgl.rlEnd();

            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            // Edge 3
            context.rlgl.rlVertex2f(v1.x, v1.y);
            context.rlgl.rlVertex2f(v2.x, v2.y);
            context.rlgl.rlVertex2f(v4.x, v4.y);

            context.rlgl.rlVertex2f(v2.x, v2.y);
            context.rlgl.rlVertex2f(v5.x, v5.y);
            context.rlgl.rlVertex2f(v4.x, v4.y);

            // Edge 1
            context.rlgl.rlVertex2f(v2.x, v2.y);
            context.rlgl.rlVertex2f(v3.x, v3.y);
            context.rlgl.rlVertex2f(v5.x, v5.y);

            context.rlgl.rlVertex2f(v3.x, v3.y);
            context.rlgl.rlVertex2f(v6.x, v6.y);
            context.rlgl.rlVertex2f(v5.x, v5.y);

            // Edge 2
            context.rlgl.rlVertex2f(v3.x, v3.y);
            context.rlgl.rlVertex2f(v1.x, v1.y);
            context.rlgl.rlVertex2f(v4.x, v4.y);

            context.rlgl.rlVertex2f(v3.x, v3.y);
            context.rlgl.rlVertex2f(v4.x, v4.y);
            context.rlgl.rlVertex2f(v6.x, v6.y);

            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a triangle fan defined by points
     * NOTE: First vertex provided is the center, shared by all triangles
     * By default, following vertex should be provided in counter-clockwise order
     *
     * @param points      Array of X, Y coordinates
     * @param pointsCount number of points
     * @param color       color to draw fan
     */
    public void DrawTriangleFan(Vector2[] points, int pointsCount, Color color) {
        if(pointsCount >= 3) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            for(int i = 1; i < pointsCount - 1; i++) {
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(points[0].x, points[0].y);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(points[i].x, points[i].y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(points[i + 1].x, points[i + 1].y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(points[i + 1].x, points[i + 1].y);
            }
            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
    }

    /**
     * Draw a triangle strip defined by points
     * NOTE: Every new vertex connects with previous two
     *
     * @param points      Array of X, Y coordinates
     * @param color       color to draw strip
     */
    public void DrawTriangleStrip(Vector2[] points, Color color) {
        if (points.length >= 3) {
            context.rlgl.rlBegin(RL_TRIANGLES);
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            for (int i = 2; i < points.length; i++) {
                if ((i%2) == 0) {
                    context.rlgl.rlVertex2f(points[i].x, points[i].y);
                    context.rlgl.rlVertex2f(points[i - 2].x, points[i - 2].y);
                    context.rlgl.rlVertex2f(points[i - 1].x, points[i - 1].y);
                }
                else {
                    context.rlgl.rlVertex2f(points[i].x, points[i].y);
                    context.rlgl.rlVertex2f(points[i - 1].x, points[i - 1].y);
                    context.rlgl.rlVertex2f(points[i - 2].x, points[i - 2].y);
                }
            }
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a color-filled rectangle
     *
     * @param posX   X coordinate of the rectangle (top left)
     * @param posY   Y coordinate of the rectangle (top left)
     * @param width  width of the rectangle
     * @param height height of the rectangle
     * @param color  color to draw rectangle
     */
    public void DrawRectangle(int posX, int posY, int width, int height, Color color) {
        DrawRectangleV(new Vector2((float) posX, (float) posY), new Vector2((float) width, (float) height), color);
    }

    /**
     * Draw a color-filled rectangle (Vector version)
     * NOTE: On OpenGL 3.3 and ES2 we use QUADS to avoid drawing order issues (view rlglDraw)
     *
     * @param position X, Y coordinate pair
     * @param size     Width, Height pair
     * @param color    color to draw rectangle
     */
    public void DrawRectangleV(Vector2 position, Vector2 size, Color color) {
        DrawRectanglePro(new Rectangle(position.x, position.y, size.x, size.y), new Vector2(0.0f, 0.0f), 0.0f, color);
    }

    /**
     * Draw a color-filled rectangle
     *
     * @param rec   rectangle shape to draw
     * @param color color to draw rectangle
     */
    public void DrawRectangleRec(Rectangle rec, Color color) {
        DrawRectanglePro(rec, new Vector2(0.0f, 0.0f), 0.0f, color);
    }

    /**
     * Draw a color-filled rectangle with pro parameters
     *
     * @param rec      rectangle shape to draw
     * @param origin   X, Y coordinate
     * @param rotation degrees to rotate rectangle
     * @param color    color to draw rectangle
     */
    public void DrawRectanglePro(Rectangle rec, Vector2 origin, float rotation, Color color) {
        Vector2 topLeft = new Vector2();
        Vector2 topRight = new Vector2();
        Vector2 bottomLeft = new Vector2();
        Vector2 bottomRight = new Vector2();

        // Only calculate rotation if needed
        if (rotation == 0.0f) {
            float x = rec.x - origin.x;
            float y = rec.y - origin.y;
            topLeft = new Vector2(x, y);
            topRight = new Vector2(x + rec.width, y);
            bottomLeft = new Vector2(x, y + rec.height);
            bottomRight = new Vector2(x + rec.width, y + rec.height);
        }
        else {
            float sinRotation = (float) Math.sin(rotation*DEG2RAD);
            float cosRotation = (float) Math.cos(rotation*DEG2RAD);
            float x = rec.x;
            float y = rec.y;
            float dx = -origin.x;
            float dy = -origin.y;

            topLeft.x = x + dx*cosRotation - dy*sinRotation;
            topLeft.y = y + dx*sinRotation + dy*cosRotation;

            topRight.x = x + (dx + rec.width)*cosRotation - dy*sinRotation;
            topRight.y = y + (dx + rec.width)*sinRotation + dy*cosRotation;

            bottomLeft.x = x + dx*cosRotation - (dy + rec.height)*sinRotation;
            bottomLeft.y = y + dx*sinRotation + (dy + rec.height)*cosRotation;

            bottomRight.x = x + (dx + rec.width)*cosRotation - (dy + rec.height)*sinRotation;
            bottomRight.y = y + (dx + rec.width)*sinRotation + (dy + rec.height)*cosRotation;
        }

        if (SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlNormal3f(0.0f, 0.0f, 1.0f);
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(topLeft.x, topLeft.y);

            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(bottomLeft.x, bottomLeft.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(bottomRight.x, bottomRight.y);

            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(topRight.x, topRight.y);

            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlCheckRenderBatchLimit(6);

            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlVertex2f(topLeft.x, topLeft.y);
            context.rlgl.rlVertex2f(bottomLeft.x, bottomLeft.y);
            context.rlgl.rlVertex2f(topRight.x, topRight.y);

            context.rlgl.rlVertex2f(topRight.x, topRight.y);
            context.rlgl.rlVertex2f(bottomLeft.x, bottomLeft.y);
            context.rlgl.rlVertex2f(bottomRight.x, bottomRight.y);

            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a vertical-gradient-filled rectangle
     *
     * @param posX   X coordinate position
     * @param posY   Y coordinate position
     * @param width  width of the rectangle
     * @param height height of the rectangle
     * @param top color at the beginning of the gradient (bottom)
     * @param bottom color at the end of the gradient (top)
     */
    public void DrawRectangleGradientV(int posX, int posY, int width, int height, Color top, Color bottom) {
        DrawRectangleGradientEx(new Rectangle((float) posX, (float) posY, (float) width, (float) height), top, bottom, bottom, top);
    }

    /**
     * Draw a vertical-gradient-filled rectangle
     *
     * @param posX   X coordinate position
     * @param posY   Y coordinate position
     * @param width  width of the rectangle
     * @param height height of the rectangle
     * @param left color at the beginning of the gradient (left)
     * @param right color at the end of the gradient (right)
     */
    public void DrawRectangleGradientH(int posX, int posY, int width, int height, Color left, Color right) {
        DrawRectangleGradientEx(new Rectangle((float) posX, (float) posY, (float) width, (float) height), left, left, right, right);
    }

    /**
     * Draw a gradient-filled rectangle with custom vertex colors. Colors are in counter-clockwise order.
     *
     * @param rec Rectangle to draw
     * @param col1 Color of gradient at top left corner
     * @param col2 Color of gradient at bottom left corner
     * @param col3 Color of gradient at bottom right corner
     * @param col4 Color of gradient at top right corner
     */
    public void DrawRectangleGradientEx(Rectangle rec, Color col1, Color col2, Color col3, Color col4) {
        context.rlgl.rlSetTexture(GetShapesTexture().id);
        Rectangle shapeRect = GetShapesTextureRectangle();

        context.rlgl.rlBegin(RL_QUADS);

        context.rlgl.rlNormal3f(0.0f, 0.0f, 1.0f);

        // NOTE: Default raylib font character 95 is a white square
        context.rlgl.rlColor4ub(col1.r, col1.g, col1.b, col1.a);
        context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
        context.rlgl.rlVertex2f(rec.x, rec.y);

        context.rlgl.rlColor4ub(col2.r, col2.g, col2.b, col2.a);
        context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
        context.rlgl.rlVertex2f(rec.x, rec.y + rec.height);

        context.rlgl.rlColor4ub(col3.r, col3.g, col3.b, col3.a);
        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
        context.rlgl.rlVertex2f(rec.x + rec.width, rec.y + rec.height);

        context.rlgl.rlColor4ub(col4.r, col4.g, col4.b, col4.a);
        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
        context.rlgl.rlVertex2f(rec.x + rec.width, rec.y);

        context.rlgl.rlEnd();
        context.rlgl.rlSetTexture(0);
    }

    /**
     * Draw rectangle outline
     * WARNING: All Draw*Lines() functions use RL_LINES for drawing,
     * it implies flushing the current batch and changing draw mode to RL_LINES,
     * but it solves another issue: https://github.com/raysan5/raylib/issues/3884
     *
     * @param posX   X coordinate of rectangle position
     * @param posY   Y coordinate of rectangle position
     * @param width  Width of rectangle
     * @param height Height of rectangle
     * @param color  Color to draw rectangle
     */
    public void DrawRectangleLines(int posX, int posY, int width, int height, Color color) {
        Matrix mat = context.rlgl.rlGetMatrixTransform();
        float xOffset = 0.5f/mat.m0;
        float yOffset = 0.5f/mat.m5;

        context.rlgl.rlBegin(RL_LINES);
        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
        context.rlgl.rlVertex2f((float)posX + xOffset, (float)posY + yOffset);
        context.rlgl.rlVertex2f((float)posX + (float)width - xOffset, (float)posY + yOffset);

        context.rlgl.rlVertex2f((float)posX + (float)width - xOffset, (float)posY + yOffset);
        context.rlgl.rlVertex2f((float)posX + (float)width - xOffset, (float)posY + (float)height - yOffset);

        context.rlgl.rlVertex2f((float)posX + (float)width - xOffset, (float)posY + (float)height - yOffset);
        context.rlgl.rlVertex2f((float)posX + xOffset, (float)posY + (float)height - yOffset);

        context.rlgl.rlVertex2f((float)posX + xOffset, (float)posY + (float)height - yOffset);
        context.rlgl.rlVertex2f((float)posX + xOffset, (float)posY + yOffset);
        context.rlgl.rlEnd();

        /*
        if(SUPPORT_QUADS_DRAW_MODE) {
            DrawRectangle(posX, posY, width, 1, color);
            DrawRectangle(posX + width - 1, posY + 1, 1, height - 2, color);
            DrawRectangle(posX, posY + height - 1, width, 1, color);
            DrawRectangle(posX, posY + 1, 1, height - 2, color);
        }
        else{
            context.rlgl.rlBegin(RL_LINES);
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2i(posX + 1, posY + 1);
            context.rlgl.rlVertex2i(posX + width, posY + 1);

            context.rlgl.rlVertex2i(posX + width, posY + 1);
            context.rlgl.rlVertex2i(posX + width, posY + height);

            context.rlgl.rlVertex2i(posX + width, posY + height);
            context.rlgl.rlVertex2i(posX + 1, posY + height);

            context.rlgl.rlVertex2i(posX + 1, posY + height);
            context.rlgl.rlVertex2i(posX + 1, posY + 1);
            context.rlgl.rlEnd();
        }
         */
    }

    /**
     * Draw rectangle outline, specifying line thickness
     *
     * @param rec       Rectangle to draw
     * @param thick Thickness of rectangle lines
     * @param color     Color to draw rectangle
     */
    public void DrawRectangleLinesEx(Rectangle rec, float thick, Color color) {
        if ((thick > rec.width/2) || (thick > rec.height/2)) {
            if (rec.width >= rec.height) {
                thick = rec.height/2;
            }
            else if (rec.width <= rec.height) {
                thick = rec.width/2;
            }
        }

        if (thick > 0.0f) {
            // When rec = { x, y, 8.0f, 6.0f } and thick = 2, the following
            // four rectangles are drawn ([T]op, [B]ottom, [L]eft, [R]ight):
            //
            //   TTTTTTTT
            //   TTTTTTTT
            //   LL    RR
            //   LL    RR
            //   BBBBBBBB
            //   BBBBBBBB
            //

            Rectangle top = new Rectangle(rec.x, rec.y, rec.width, thick);
            Rectangle bottom = new Rectangle(rec.x, rec.y - thick + rec.height, rec.width, thick);
            Rectangle left = new Rectangle(rec.x, rec.y + thick, thick, rec.height - thick*2.0f);
            Rectangle right = new Rectangle(rec.x - thick + rec.width, rec.y + thick, thick, rec.height - thick*2.0f);

            DrawRectangleRec(top, color);
            DrawRectangleRec(bottom, color);
            DrawRectangleRec(left, color);
            DrawRectangleRec(right, color);
        }
        else {
            // When rec = { x, y, 8.0f, 6.0f } and thick = -2, the following
            // four rectangles are drawn ([T]op, [B]ottom, [L]eft, [R]ight):
            //
            //   TTTTTTTTTTTT
            //   TTTTTTTTTTTT
            //   LL        RR
            //   LL        RR
            //   LL        RR
            //   LL        RR
            //   LL        RR
            //   LL        RR
            //   BBBBBBBBBBBB
            //   BBBBBBBBBBBB
            //

            thick *= -1.0f;

            Rectangle top = new Rectangle(rec.x - thick, rec.y - thick, rec.width + thick*2.0f, thick);
            Rectangle bottom = new Rectangle(rec.x - thick, rec.y + rec.height, rec.width + thick*2.0f, thick);
            Rectangle left = new Rectangle(rec.x - thick, rec.y, thick, rec.height);
            Rectangle right = new Rectangle(rec.x + rec.width, rec.y, thick, rec.height);

            DrawRectangleRec(top, color);
            DrawRectangleRec(bottom, color);
            DrawRectangleRec(left, color);
            DrawRectangleRec(right, color);
        }
    }

    /**
     * Draw rectangle with rounded edges
     *
     * @param rec       Rectangle to draw
     * @param roundness degree to round corners
     * @param segments  number of segments
     * @param color     color to draw rectangle
     */
    public void DrawRectangleRounded(Rectangle rec, float roundness, int segments, Color color) {
        // Not a rounded rectangle
        if(roundness <= 0.0f) {
            DrawRectangleRec(rec, color);
            return;
        }

        if(roundness >= 1.0f) {
            roundness = 1.0f;
        }

        // Calculate corner radius
        float radius = (rec.width > rec.height) ? (rec.height * roundness) / 2 : (rec.width * roundness) / 2;
        if(radius <= 0.0f) {
            return;
        }

        // Calculate number of segments to use for the corners
        if(segments < 1) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / radius, 2) - 1);
            segments = (int) (Math.ceil(2 * PI / th) / 4.0f);
            if(segments <= 0) {
                segments = 4;
            }
        }

        float stepLength = 90.0f / (float) segments;

        /*
            Quick sketch to make sense of all of this,
            there are 9 parts to draw, also mark the 12 points used

                  P0____________________P1
                  /|                    |\
                 /1|          2         |3\
             P7 /__|____________________|__\ P2
               |   |P8                P9|   |
               | 8 |          9         | 4 |
               | __|____________________|__ |
             P6 \  |P11              P10|  / P3
                 \7|          6         |5/
                  \|____________________|/
                  P5                    P4
        */

        // The x-coordinates used for the rounded rect
        float x0 = rec.x + radius;
        float x1 = (rec.x + rec.width) - radius;
        float x2 = rec.x + rec.width;
        float x3 = rec.x;

        // The y-coordinates used for the rounded rect
        float y0 = rec.y;
        float y1 = rec.y + radius;
        float y2 = (rec.y + rec.height) - radius;
        float y3 = rec.y + rec.height;

        Vector2[] points = {
            new Vector2(x0, y0), // P0
            new Vector2(x1, y0), // P1
            new Vector2(x2, y1), // P2
            new Vector2(x2, y2), // P3
            new Vector2(x1, y3), // P4
            new Vector2(x0, y3), // P5
            new Vector2(x3, y2), // P6
            new Vector2(x3, y1), // P7
            new Vector2(x0, y1), // P8
            new Vector2(x1, y1), // P9
            new Vector2(x1, y2), // P10
            new Vector2(x0, y2)  // P11
        };

        Vector2[] centers = { points[8], points[9], points[10], points[11] };
        float[] angles = { 180.0f, 270.0f, 0.0f, 90.0f };

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);
            // Draw all of the 4 corners: [1] Upper Left Corner, [3] Upper Right Corner, [5] Lower Right Corner, [7] Lower Left Corner
            // Hope the compiler is smart enough to unroll this loop
            for(int k = 0; k < 4; k++) {
                float angle = angles[k];
                Vector2 center = centers[k];
                // NOTE: Every QUAD actually represents two segments
                for(int i = 0; i < segments / 2; i++) {
                    context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f(center.x, center.y);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * radius), (float) (center.y + Math.sin(DEG2RAD * angle) * radius));

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * radius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * radius));

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength * 2)) * radius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength * 2)) * radius));

                    angle += (stepLength * 2);
                }
                // NOTE: In case number of segments is odd, we add one last piece to the cake
                if(segments % 2 == 1) {
                    context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                    context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
                    context.rlgl.rlVertex2f(center.x, center.y);

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));

                    context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
                    context.rlgl.rlVertex2f(center.x, center.y);
                }
            }

            // [2] Upper Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[0].x, points[0].y);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[1].x, points[1].y);

            // [4] Right Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[2].x, points[2].y);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[3].x, points[3].y);

            // [6] Bottom Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[5].x, points[5].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[4].x, points[4].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);

            // [8] Left Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[7].x, points[7].y);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[6].x, points[6].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);

            // [9] Middle Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);

            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else{
            context.rlgl.rlCheckRenderBatchLimit(12 * segments + 5 * 6);

            context.rlgl.rlBegin(RL_TRIANGLES);
            // Draw all of the 4 corners: [1] Upper Left Corner, [3] Upper Right Corner, [5] Lower Right Corner, [7] Lower Left Corner
            for(int k = 0; k < 4; k++) // Hope the compiler is smart enough to unroll this loop
            {
                float angle = angles[k];
                Vector2 center = centers[k];
                for(int i = 0; i < segments; i++) {
                    context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                    context.rlgl.rlVertex2f(center.x, center.y);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));
                    angle += stepLength;
                }
            }

            // [2] Upper Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[0].x, points[0].y);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlVertex2f(points[1].x, points[1].y);
            context.rlgl.rlVertex2f(points[0].x, points[0].y);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);

            // [4] Right Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlVertex2f(points[3].x, points[3].y);
            context.rlgl.rlVertex2f(points[2].x, points[2].y);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlVertex2f(points[3].x, points[3].y);

            // [6] Bottom Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlVertex2f(points[5].x, points[5].y);
            context.rlgl.rlVertex2f(points[4].x, points[4].y);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlVertex2f(points[4].x, points[4].y);

            // [8] Left Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[7].x, points[7].y);
            context.rlgl.rlVertex2f(points[6].x, points[6].y);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlVertex2f(points[7].x, points[7].y);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);

            // [9] Middle Rectangle
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlVertex2f(points[11].x, points[11].y);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlVertex2f(points[9].x, points[9].y);
            context.rlgl.rlVertex2f(points[8].x, points[8].y);
            context.rlgl.rlVertex2f(points[10].x, points[10].y);
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw rectangle with rounded edges
     * @param rec
     * @param roundness
     * @param segments
     * @param color
     */
    public void DrawRectangleRoundedLines(Rectangle rec, float roundness, int segments, Color color) {
        // Not a rounded rectangle
        if (roundness <= 0.0f) {
            DrawRectangleLines((int)rec.x, (int)rec.y, (int)rec.width, (int)rec.height, color);
            return;
        }

        if (roundness >= 1.0f) {
            roundness = 1.0f;
        }

        // Calculate corner radius
        float radius = (rec.width > rec.height)? (rec.height*roundness)/2 : (rec.width*roundness)/2;
        if (radius <= 0.0f){
            return;
        }

        // Calculate number of segments to use for the corners
        if (segments < 1) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2*Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE/radius, 2) - 1);
            segments = (int)Math.ceil((2*PI/th)/4.0f);
            if (segments <= 0) segments = 4;
        }

        float stepLength = 90.0f/(float)segments;

        /*
        Quick sketch to make sense of all of this,
        marks the 8 + 4 (corner centers P8-11) points used

               P0 ------------------ P1
              /                        \
             /                          \
         P7 /                            \ P2
           |    *P8               P9*     |
           |                              |
           |                              |
         P6 \   *P11             P10*    / P3
             \                          /
              \                        /
               P5 ------------------ P4
        */

        // The x-coordinates used for the outline
        float x0 = rec.x + radius + 0.5f;
        float x1 = (rec.x + rec.width) - radius - 0.5f;
        float x2 = (rec.x + rec.width) - 0.5f;
        float x3 = rec.x + 0.5f;

        // The y-coordinates used for the outline
        float y0 = rec.y + 0.5f;
        float y1 = rec.y + radius + 0.5f;
        float y2 = (rec.y + rec.height) - radius - 0.5f;
        float y3 = (rec.y + rec.height) - 0.5f;

        Vector2[] points = {
            new Vector2(x0, y0), // P0
            new Vector2(x1, y0), // P1
            new Vector2(x2, y1), // P2
            new Vector2(x2, y2), // P3
            new Vector2(x1, y3), // P4
            new Vector2(x0, y3), // P5
            new Vector2(x3, y2), // P6
            new Vector2(x3, y1), // P7
        };

        Vector2[] centers = {
            new Vector2(x0, y1), // P8
            new Vector2(x1, y1), // P9
            new Vector2(x1, y2), // P10
            new Vector2(x0, y2)  // P11
        };

        float[] angles = { 180.0f, 270.0f, 0.0f, 90.0f };

        context.rlgl.rlBegin(RL_LINES);
        // Draw all the 4 corners first: Upper Left Corner, Upper Right Corner, Lower Right Corner, Lower Left Corner
        for (int k = 0; k < 4; k++) {
            float angle = angles[k];
            Vector2 center = centers[k];

            for (int i = 0; i < segments; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));
                angle += stepLength;
            }
        }

        // And now the remaining 4 lines
        for (int i = 0; i < 8; i += 2) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(points[i].x, points[i].y);
            context.rlgl.rlVertex2f(points[i + 1].x, points[i + 1].y);
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw rectangle outline with rounded edges
     *
     * @param rec       Rectangle to draw
     * @param roundness degree to round corners
     * @param segments  number of segments
     * @param thick thickness of lines
     * @param color     color to draw rectangle
     */
    public void DrawRectangleRoundedLinesEx(Rectangle rec, float roundness, int segments, float thick, Color color) {
        // Not a rounded rectangle
        if (roundness <= 0.0f) {
            DrawRectangleLinesEx(rec, thick, color);
            return;
        }

        if (roundness >= 1.0f) {
            roundness = 1.0f;
        }

        float roundedOutlineThick = 0.0f;
        float outerRadius = 0.0f;
        float innerRadius = 0.0f;
        if (thick >= 0.0f) {
            // Calculate corner radius
            float radius = (rec.width > rec.height) ? (rec.height * roundness) / 2 : (rec.width * roundness) / 2;
            if(radius <= 0.0f) return;

            outerRadius = radius;
            innerRadius = outerRadius - thick;

            // The maximum thickness the outline can have and still be rounded on the interior edge is equal to the corner radius
            // Put another way, when `innerRadius <= 0`, the interior of the outline is just a normal rectangle with no rounding
            if(innerRadius <= 0.0f) {
                innerRadius = 0.0f;
                roundedOutlineThick = outerRadius;

                // Draw the not-rounded portion of the outline
                DrawRectangleLinesEx(new Rectangle(rec.x + outerRadius, rec.y + outerRadius, rec.width - outerRadius*2.0f, rec.height - outerRadius*2.0f), thick - outerRadius, color);
            }
            else {
                roundedOutlineThick = thick;
            }

            // Calculate number of segments to use for the corners
            if (segments < 1) {
                // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
                float th = (float) Math.acos(2*Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE/outerRadius, 2) - 1);
                segments = (int) Math.ceil((2*PI/th)/4.0f);
                if (segments <= 0) {
                    segments = 4;
                }
            }
        }
        else {
            // Calculate corner radius
            float radius = (rec.width > rec.height)? (rec.height*roundness)/2 : (rec.width*roundness)/2;
            if (radius <= 0.0f) {
                return; // Only possible if the rectangle has 0 width or height
            }

            // Expand the rectangle
            rec.x += thick;
            rec.y += thick;
            rec.width -= thick*2.0f;
            rec.height -= thick*2.0f;

            innerRadius = radius;
            outerRadius = innerRadius - thick;
            roundedOutlineThick = -thick;

            // Calculate number of segments to use for the corners
            if (segments < 1) {
                // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
                float th = (float) Math.acos(2*Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE/innerRadius, 2) - 1);
                segments = (int) Math.ceil((2*PI/th)/4.0f);
                if (segments <= 0) { segments = 4;
                }
            }
        }

        float stepLength = 90.0f/(float)segments;

        /*
            Quick sketch to make sense of all of this,
            marks the 16 + 4(corner centers P16-19) points used

                   P0 ================== P1
                  // P8                P9 \\
                 //                        \\
             P7 // P15                  P10 \\ P2
               ||   *P16             P17*    ||
               ||                            ||
               || P14                   P11  ||
             P6 \\  *P19             P18*   // P3
                 \\                        //
                  \\ P13              P12 //
                   P5 ================== P4
        */
        Vector2[] point = new Vector2[]{
                new Vector2(rec.x + innerRadius + 0.5f, rec.y - thick + 0.5f),
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, rec.y - thick + 0.5f),
                new Vector2(rec.x + rec.width + thick - 0.5f, rec.y + innerRadius + 0.5f), // PO, P1, P2
                new Vector2(rec.x + rec.width + thick - 0.5f, (rec.y + rec.height) - innerRadius - 0.5f),
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, rec.y + rec.height + thick - 0.5f), // P3, P4
                new Vector2(rec.x + innerRadius + 0.5f, rec.y + rec.height + thick - 0.5f),
                new Vector2(rec.x - thick + 0.5f, (rec.y + rec.height) - innerRadius - 0.5f),
                new Vector2(rec.x - thick + 0.5f, rec.y + innerRadius + 0.5f), // P5, P6, P7
                new Vector2(rec.x + innerRadius + 0.5f, rec.y + 0.5f),
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, rec.y + 0.5f), // P8, P9
                new Vector2(rec.x + rec.width - 0.5f, rec.y + innerRadius + 0.5f),
                new Vector2(rec.x + rec.width - 0.5f, (rec.y + rec.height) - innerRadius - 0.5f), // P10, P11
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, rec.y + rec.height - 0.5f),
                new Vector2(rec.x + innerRadius + 0.5f, rec.y + rec.height - 0.5f), // P12, P13
                new Vector2(rec.x + 0.5f, (rec.y + rec.height) - innerRadius - 0.5f),
                new Vector2(rec.x + 0.5f, rec.y + innerRadius + 0.5f) // P14, P15
        };

        Vector2[] centers = {
                new Vector2(rec.x + innerRadius + 0.5f, rec.y + innerRadius + 0.5f),
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, rec.y + innerRadius + 0.5f), // P16, P17
                new Vector2((rec.x + rec.width) - innerRadius - 0.5f, (rec.y + rec.height) - innerRadius - 0.5f),
                new Vector2(rec.x + innerRadius + 0.5f, (rec.y + rec.height) - innerRadius - 0.5f) // P18, P19
        };

        float[] angles = {180.0f, 270.0f, 0.0f, 90.0f};

        if(thick > 1) {
            if(SUPPORT_QUADS_DRAW_MODE) {
                context.rlgl.rlSetTexture(GetShapesTexture().id);
                Rectangle shapeRect = GetShapesTextureRectangle();

                context.rlgl.rlBegin(RL_QUADS);
                // Draw all of the 4 corners first: Upper Left Corner, Upper Right Corner, Lower Right Corner, Lower Left Corner
                // Hope the compiler is smart enough to unroll this loop
                for(int k = 0; k < 4; ++k) {
                    float angle = angles[k];
                    Vector2 center = centers[k];
                    for(int i = 0; i < segments; i++) {
                        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                        context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*innerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*innerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*innerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*innerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*outerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*outerRadius));

                        context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*outerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*outerRadius));

                        angle += stepLength;
                    }
                }

                // Upper rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[0].x, point[0].y);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[8].x, point[8].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[9].x, point[9].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[1].x, point[1].y);

                // Right rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[2].x, point[2].y);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[10].x, point[10].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[11].x, point[11].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[3].x, point[3].y);

                // Lower rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[13].x, point[13].y);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[5].x, point[5].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[4].x, point[4].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[12].x, point[12].y);

                // Left rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[15].x, point[15].y);
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[7].x, point[7].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(point[6].x, point[6].y);
                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(point[14].x, point[14].y);

                context.rlgl.rlEnd();
                context.rlgl.rlSetTexture(0);
            }
            else{
                context.rlgl.rlBegin(RL_TRIANGLES);

                // Draw all of the 4 corners first: Upper Left Corner, Upper Right Corner, Lower Right Corner, Lower Left Corner
                for(int k = 0; k < 4; ++k) {
                    float angle = angles[k];
                    Vector2 center = centers[k];

                    for(int i = 0; i < segments; i++) {
                        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*innerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*innerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*innerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*innerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*outerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*outerRadius));

                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*innerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*innerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*outerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*outerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*outerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*outerRadius));
                        angle += stepLength;
                    }
                }

                // Upper rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f(point[0].x, point[0].y);
                context.rlgl.rlVertex2f(point[8].x, point[8].y);
                context.rlgl.rlVertex2f(point[9].x, point[9].y);
                context.rlgl.rlVertex2f(point[1].x, point[1].y);
                context.rlgl.rlVertex2f(point[0].x, point[0].y);
                context.rlgl.rlVertex2f(point[9].x, point[9].y);

                // Right rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f(point[10].x, point[10].y);
                context.rlgl.rlVertex2f(point[11].x, point[11].y);
                context.rlgl.rlVertex2f(point[3].x, point[3].y);
                context.rlgl.rlVertex2f(point[2].x, point[2].y);
                context.rlgl.rlVertex2f(point[10].x, point[10].y);
                context.rlgl.rlVertex2f(point[3].x, point[3].y);

                // Lower rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f(point[13].x, point[13].y);
                context.rlgl.rlVertex2f(point[5].x, point[5].y);
                context.rlgl.rlVertex2f(point[4].x, point[4].y);
                context.rlgl.rlVertex2f(point[12].x, point[12].y);
                context.rlgl.rlVertex2f(point[13].x, point[13].y);
                context.rlgl.rlVertex2f(point[4].x, point[4].y);

                // Left rectangle
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f(point[7].x, point[7].y);
                context.rlgl.rlVertex2f(point[6].x, point[6].y);
                context.rlgl.rlVertex2f(point[14].x, point[14].y);
                context.rlgl.rlVertex2f(point[15].x, point[15].y);
                context.rlgl.rlVertex2f(point[7].x, point[7].y);
                context.rlgl.rlVertex2f(point[14].x, point[14].y);
                context.rlgl.rlEnd();
            }
        }
        else{
            // Use LINES to draw the outline
            context.rlgl.rlBegin(RL_LINES);

            // Draw all of the 4 corners first: Upper Left Corner, Upper Right Corner, Lower Right Corner, Lower Left Corner
            // Hope the compiler is smart enough to unroll this loop
            for(int k = 0; k < 4; ++k) {
                float angle = angles[k];
                Vector2 center = centers[k];

                for(int i = 0; i < segments; i++) {
                    context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
                    context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerRadius));
                    angle += stepLength;
                }
            }

            // And now the remaining 4 lines
            for(int i = 0; i < 8; i += 2) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                context.rlgl.rlVertex2f(point[i].x, point[i].y);
                context.rlgl.rlVertex2f(point[i + 1].x, point[i + 1].y);
            }

            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a regular polygon of n sides
     *
     * @param center   X, Y coordinates of polygon center
     * @param sides    number of sides
     * @param radius   length of polygon radius
     * @param rotation degrees to rotate polygon
     * @param color    Color to draw polygon
     */
    public void DrawPoly(Vector2 center, int sides, float radius, float rotation, Color color) {
        if (sides < 3) {
            sides = 3;
        }
        float centralAngle = rotation*DEG2RAD;
        float angleStep = 360.0f/(float)sides*DEG2RAD;

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);
            for (int i = 0; i < sides; i++) {
                float nextAngle = centralAngle + angleStep;
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * radius), (float) (center.y + Math.sin(centralAngle) * radius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * radius), (float) (center.y + Math.sin(nextAngle) * radius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * radius), (float) (center.y + Math.sin(centralAngle) * radius));

                centralAngle = nextAngle;
            }
            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);
            for (int i = 0; i < sides; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle + angleStep) * radius), (float) (center.y + Math.sin(centralAngle + angleStep) * radius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * radius), (float) (center.y + Math.sin(centralAngle) * radius));

                centralAngle += angleStep;
            }
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a polygon outline of n sides
     *
     * @param center   X, Y coordinates of polygon center
     * @param sides    number of sides
     * @param radius   length of polygon radius
     * @param rotation degrees to rotate polygon
     * @param color    Color to draw polygon
     */
    public void DrawPolyLines(Vector2 center, int sides, float radius, float rotation, Color color) {
        if (sides < 3) {
            sides = 3;
        }
        float centralAngle = rotation*DEG2RAD;
        float angleStep = 360.0f/(float)sides*DEG2RAD;

        context.rlgl.rlBegin(RL_LINES);
        for (int i = 0; i < sides; i++) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle)*radius), (float) (center.y + Math.sin(centralAngle)*radius));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle + angleStep)*radius), (float) (center.y + Math.sin(centralAngle + angleStep)*radius));

            centralAngle += angleStep;
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw a polygon outline of n sides
     *
     * @param center   X, Y coordinates of polygon center
     * @param sides    number of sides
     * @param radius   length of polygon radius
     * @param rotation degrees to rotate polygon
     * @param thick thickness of lines in pixels
     * @param color    Color to draw polygon
     */
    public void DrawPolyLinesEx(Vector2 center, int sides, float radius, float rotation, float thick, Color color) {
        if (sides < 3) {
            sides = 3;
        }

        float centralAngle = rotation*DEG2RAD;
        float exteriorAngle = 360.0f/(float)sides*DEG2RAD;
        float innerRadius = (float) (radius - (thick*Math.cos(DEG2RAD*exteriorAngle/2.0f)));

        if (SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);
            for (int i = 0; i < sides; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                float nextAngle = centralAngle + exteriorAngle;

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * radius), (float) (center.y + Math.sin(centralAngle) * radius));

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * innerRadius), (float) (center.y + Math.sin(centralAngle) * innerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * innerRadius), (float) (center.y + Math.sin(nextAngle) * innerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * radius), (float) (center.y + Math.sin(nextAngle) * radius));

                centralAngle = nextAngle;
            }
            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);
            for (int i = 0; i < sides; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
                float nextAngle = centralAngle + exteriorAngle;

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * radius), (float) (center.y + Math.sin(nextAngle) * radius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * radius), (float) (center.y + Math.sin(centralAngle) * radius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * innerRadius), (float) (center.y + Math.sin(centralAngle) * innerRadius));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(centralAngle) * innerRadius), (float) (center.y + Math.sin(centralAngle) * innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * innerRadius), (float) (center.y + Math.sin(nextAngle) * innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(nextAngle) * radius), (float) (center.y + Math.sin(nextAngle) * radius));

                centralAngle = nextAngle;
            }
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a color-filled circle
     *
     * @param centerX X coordinate of circle center
     * @param centerY Y coordinate of circle center
     * @param radius  length of circle radius
     * @param color   color to fill circle
     */
    public void DrawCircle(int centerX, int centerY, float radius, Color color) {
        DrawCircleV(new Vector2((float) centerX, (float) centerY), radius, color);
    }

    /**
     * Draw a color-filled circle (Vector version)
     * NOTE: On OpenGL 3.3 and ES2 we use QUADS to avoid drawing order issues (view rlglDraw)
     *
     * @param center X, Y position of circle center
     * @param radius length of circle radius
     * @param color  color to draw circle
     */
    public void DrawCircleV(Vector2 center, float radius, Color color) {
        DrawCircleSector(center, radius, 0, 360, 36, color);
    }

    /**
     * Draw a gradient-filled circle
     * NOTE: Gradient goes from center (inner) to border (outer)
     *
     * @param center X, Y coordinate of circle center
     * @param radius length of circle radius
     * @param inner color at the beginning of the gradient
     * @param outer color at the end of the gradient
     */
    public void DrawCircleGradient(Vector2 center, float radius, Color inner, Color outer) {
        context.rlgl.rlBegin(RL_TRIANGLES);
        for (int i = 0; i < 360; i += 10) {
            context.rlgl.rlColor4ub(inner.r, inner.g, inner.b, inner.a);
            context.rlgl.rlVertex2f(center.x, center.y);
            context.rlgl.rlColor4ub(outer.r, outer.g, outer.b, outer.a);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(i + 10))*radius), (float) (center.y + Math.sin(DEG2RAD*(i + 10))*radius));
            context.rlgl.rlColor4ub(outer.r, outer.g, outer.b, outer.a);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*i)*radius), (float) (center.y + Math.sin(DEG2RAD*i)*radius));
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw a piece of a circle
     *
     * @param center     X, Y position of circle center
     * @param radius     length of circle radius
     * @param startAngle angle to begin drawing circle sector
     * @param endAngle   angle to end drawing circle sector
     * @param segments   number of segments
     * @param color      color to draw circle sector
     */
    public void DrawCircleSector(Vector2 center, float radius, float startAngle, float endAngle, int segments, Color color) {
        if (startAngle == endAngle) {
            return;
        }

        if(radius <= 0.0f) {
            radius = 0.1f;  // A public void div by zero
        }

        // Function expects (endAngle > startAngle)
        if(endAngle < startAngle) {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        int minSegments = (int)Math.ceil((endAngle - startAngle)/90);

        if(segments < minSegments) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / radius, 2) - 1);
            segments = (int) ((endAngle - startAngle) * Math.ceil(2 * PI / th) / 360);

            if(segments <= 0) {
                segments = minSegments;
            }
        }

        float stepLength = (endAngle - startAngle) / (float) segments;
        float angle = startAngle;

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            // NOTE: Every QUAD actually represents two segments
            for (int i = 0; i < segments/2; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength*2.0f))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength*2.0f))*radius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));

                context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));

                angle += (stepLength*2.0f);
            }

            // NOTE: In case number of segments is odd, adding one last piece to the cake
            if ((segments%2) == 1) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, shapeRect.y/texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));

                context.rlgl.rlTexCoord2f(shapeRect.x/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, shapeRect.y/texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);
            }

            context.rlgl.rlEnd();

            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlCheckRenderBatchLimit(3*segments);

            context.rlgl.rlBegin(RL_TRIANGLES);
            for(int i = 0; i < segments; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*radius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*radius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*radius), (float) (center.y + Math.sin(DEG2RAD*angle)*radius));

                angle += stepLength;
            }
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw a piece of a circle outlines
     *
     * @param center     X, Y coordinate of circle center
     * @param radius     length of circle radius
     * @param startAngle angle to begin drawing circle sector
     * @param endAngle   angle to end drawing circle sector
     * @param segments   number of segments
     * @param color      color to draw circle sector
     */
    public void DrawCircleSectorLines(Vector2 center, float radius, float startAngle, float endAngle, int segments, Color color) {
        if (startAngle == endAngle) {
            return;
        }

        if(radius <= 0.0f) {
            radius = 0.1f;  // Avoid div by zero issue
        }

        // Function expects (endAngle > startAngle)
        if(endAngle < startAngle) {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        int minSegments = (int)Math.ceil((endAngle - startAngle)/90);

        if(segments < minSegments) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / radius, 2) - 1);
            segments = (int) ((endAngle - startAngle) * Math.ceil(2 * PI / th) / 360);

            if(segments <= 0) {
                segments = minSegments;
            }
        }

        float stepLength = (endAngle - startAngle) / (float) segments;
        float angle = startAngle;

        // Hide the cap lines when the circle is full
        boolean showCapLines = true;
        int limit = 2 * (segments + 2);
        if((endAngle - startAngle) % 360 == 0) {
            limit = 2 * segments;
            showCapLines = false;
        }

        context.rlgl.rlCheckRenderBatchLimit(limit);

        context.rlgl.rlBegin(RL_LINES);
        if(showCapLines) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(center.x, center.y);
            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * angle) * radius, center.y + (float) Math.sin(DEG2RAD * angle) * radius);
        }

        for(int i = 0; i < segments; i++) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * angle) * radius, center.y + (float) Math.sin(DEG2RAD * angle) * radius);
            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * (angle + stepLength)) * radius, center.y + (float) Math.sin(DEG2RAD * (angle + stepLength)) * radius);

            angle += stepLength;
        }

        if(showCapLines) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(center.x, center.y);
            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * angle) * radius, center.y + (float) Math.sin(DEG2RAD * angle) * radius);
        }
        context.rlgl.rlEnd();
    }

    /** 
     * Draw a piece of a circle outlines with thickness
     *
     * @param center     X, Y coordinate of circle center
     * @param radius     length of circle radius
     * @param startAngle angle to begin drawing circle sector
     * @param endAngle   angle to end drawing circle sector
     * @param segments   number of segments
     * @param thick      thickness of the lines
     * @param color      color to draw circle sector
     */
    void DrawCircleSectorLinesEx(Vector2 center, float radius, float startAngle, float endAngle, int segments, float thick, Color color) {
        if(startAngle == endAngle) return;
        if(radius <= 0.0f) return; // There's nothing to draw (also avoid div by zero)

        // Function expects (endAngle > startAngle)
        if(endAngle < startAngle) {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        boolean showCapLines = true;
        // Drawing a whole circle, things get weird without limiting the circle to 360 degrees
        if(endAngle - startAngle >= 360.0f) {
            showCapLines = thick >= 0.0f;
            endAngle = startAngle + 360.0f;
        }

        int minSegments = (int) Math.ceil((endAngle - startAngle) / 90);

        if(segments < minSegments) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / radius, 2) - 1);
            segments = (int) Math.ceil((endAngle - startAngle) * (2 * PI / th) / 360.0f);

            if(segments <= 0) segments = minSegments;
        }

        float stepLength = (endAngle - startAngle) / (float) segments;
        float angle = startAngle;

    /*
    A sketch to help make things clearer

    NOTE: Some considerations are different when `thick` is negative
          The vertices used here are still relevant, but would instead be outside of the circle
          S0 is always the center

    The circle sector outline is drawn in 3 main pieces, the circle outline, cap 1, and cap 2
    The circle outline is self explanatory
    Cap 1 covers the `startAngle` edge and cap 2 covers the `endAngle` edge
    S0 is the first shared point between the caps, and also the circle's center
    S1 is the second shared point (sometimes not shared) between the caps
      S1 is also C0 and C3 in this sketch. In certain cases, S1 goes outside of
      the circle and C0 and C3 become different points
    C1 is one of cap 1's vertices that is on the inside edge of the circle outline
    C2 is like C1, but is also on the `startAngle` edge
    C4 is cap 2's vertex that corresponds with C1
    C5 is cap 2's vertex that corresponds with C2, except on the `endAngle` edge

                   [][][][][]
               [][]        []
             []      []C4[]C5
           []    [][]  {}  {}
         []    []      {}  {}
       []    []        {}C {} <- endAngle
       []  []          {}a {}
     []    []          {}p {}
     []  []            {}2 {}
     []  []            {}  {}
     []  []            {}  {}     startAngle
     []  []            {}  S0{}{}{}{}{}{}{}{}C2[][]
     []  []            {}{}       Cap1       []  []
     []  []            S1{}{}{}{}{}{}{}{}{}{}C1  []
     []  []                                  []  []
     []    []                              []    []
       []  []       Not filled in          []  []
       []    []                          []    []
         []    []                      []    []
           []    [][]              [][]    []
             []      [][][][][][][]      []
               [][]  Circle outline  [][]
                   [][][][][][][][][]

    [] = Circle outline edge pixel
    {} = Cap outline edge pixel
    */

        // We are not drawing a circle, we are drawing an n-sided polygon
        // So, we need to adjust the outline thickness of the "circle" for it to look correct with fewer segments
        float apothem = (float) (radius * Math.cos(DEG2RAD * ((endAngle - startAngle) / 2.0f) / (float) segments));
        float radiusThick = thick * (radius / apothem);

        float outerRadius = radius;
        float innerRadius = radius - radiusThick;

        if(thick >= 0.0f) {
            if(thick >= innerRadius) {
                DrawCircleSector(center, radius, startAngle, endAngle, segments, color);
                return;
            }
        }
        else {
            float tmp = outerRadius;
            outerRadius = innerRadius;
            innerRadius = tmp;
        }

        // Cap 1 vertices
        Vector2 c0 = new Vector2();
        Vector2 c1 = new Vector2();
        Vector2 c2 = new Vector2();

        // Cap 2 vertices
        Vector2 c3 = new Vector2();
        Vector2 c4 = new Vector2();
        Vector2 c5 = new Vector2();

        // The number of angle steps that come before C1 (from `startAngle`, counter clockwise)
        int stepsBeforeC1 = 0;
        boolean s1OutsideOfCircle = false;
        // The number of angle steps that come before C0 (from `startAngle`, counter clockwise)
        // Only used if S1 is outside of the circle
        int stepsBeforeC0 = 0;

        if(showCapLines) {
            if(thick >= 0.0f) {
                c2 = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * innerRadius, center.y + Math.sin(DEG2RAD * startAngle) * innerRadius);
                c5 = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * innerRadius, center.y + Math.sin(DEG2RAD * endAngle) * innerRadius);

                // For C1 and C4, we need to find the point that lies on the circle (n-sided polygon, actually)
                // We want C1 and C4 to be `thick` pixels perpendicularly from the `startAngle` and `endAngle` edges
                // and to be on the `innerRadius` edge

                float c1Angle = (float) (RAD2DEG * Math.sin(thick / innerRadius));

                // There are more segments before C1 than there are segments being drawn,
                // so the whole circle sector must be covered
                if(c1Angle / stepLength >= (float) segments) {
                    DrawCircleSector(center, radius, startAngle, endAngle, segments, color);
                    return;
                }

                // Do this after the previous check just in case `stepLength` is really small and
                // dividing by it produces a very large number
                stepsBeforeC1 = (int) (c1Angle / stepLength);

                // The angles of the vertices on the circle outline before and after C1
                float vertexAngleBeforeC1 = stepLength * (float) stepsBeforeC1;
                float vertexAngleAfterC1 = stepLength * ((float) (stepsBeforeC1 + 1));

            /*
            Here is another sketch

            We know which outline line segment C1 is on (`vertexAngleBeforeC1` and `vertexAngleAfterC1`)
            Now we just need to know where on that line segment C1 is

            We can change our frame of reference so that `startAngle` is 0 degrees and `center` is at the origin (0, 0)
            This makes the math much simpler because now we can just go straight down by `thick` pixels and
            use the horizontal line that passes through that point to determine where C1 is on our line segment

            The line segment is defined by p1 and p2, we need C1, which is on that edge
            The 'y' axis of C1 is equal to `thick` (within this modified frame of reference)

                         p1
                         /|
                        / |
                       /  |
                      /   |
                     /    |
                    /     |
                   /      |
                  /       |
                C1---------  <-- y axis = `thick`
                /
               /
             p2
            */

                Vector2 p1 = new Vector2(Math.cos(DEG2RAD * vertexAngleBeforeC1) * innerRadius, Math.sin(DEG2RAD * vertexAngleBeforeC1) * innerRadius);
                Vector2 p2 = new Vector2(Math.cos(DEG2RAD * vertexAngleAfterC1) * innerRadius, Math.sin(DEG2RAD * vertexAngleAfterC1) * innerRadius);

                // Find the `t` of C1 between p1 and p2 ('t' as in `Lerp(start, end, t)`)
                // This is used to lerp between the actual vertices (outside of our modified frame of reference)
                // before and after C1
                float t = (p1.y - thick) / (p1.y - p2.y);

                Vector2 vertexBeforeCap1Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + vertexAngleBeforeC1)) * innerRadius, center.y + Math.sin(DEG2RAD * (startAngle + vertexAngleBeforeC1)) * innerRadius);
                Vector2 vertexAfterCap1Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + vertexAngleAfterC1)) * innerRadius, center.y + Math.sin(DEG2RAD * (startAngle + vertexAngleAfterC1)) * innerRadius);

                c1.x = vertexBeforeCap1Vertex.x + (vertexAfterCap1Vertex.x - vertexBeforeCap1Vertex.x) * t;
                c1.y = vertexBeforeCap1Vertex.y + (vertexAfterCap1Vertex.y - vertexBeforeCap1Vertex.y) * t;

                Vector2 vertexBeforeCap2Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - vertexAngleBeforeC1)) * innerRadius, center.y + Math.sin(DEG2RAD * (endAngle - vertexAngleBeforeC1)) * innerRadius);
                Vector2 vertexAfterCap2Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - vertexAngleAfterC1)) * innerRadius, center.y + Math.sin(DEG2RAD * (endAngle - vertexAngleAfterC1)) * innerRadius);

                c4.x = vertexBeforeCap2Vertex.x + (vertexAfterCap2Vertex.x - vertexBeforeCap2Vertex.x) * t;
                c4.y = vertexBeforeCap2Vertex.y + (vertexAfterCap2Vertex.y - vertexBeforeCap2Vertex.y) * t;

            /*
            Another sketch couldn't hurt

            This is a "zoomed in" view of the center of the circle sector
            You can see where S0 is, and where we want S1 to be
            `innerAngleBetweenCapEnds` is the angle of the diagonal line ('//') between the cap ends
            `S1Length` is the length of that line

            Since the caps are always parallel to `startAngle` and `endAngle`,
            we always have a right triangle we can use to determine where S1 is

             []      []
             []      []
             []  C   [] <- endAngle
             []  a   []
             []  p   []
             []  2   []  startAngle
             [][][][]S0[][][][][][]
                   //[]
                 //  [] Cap 1
               //    []
             S1      [][][][][][][]
            */

                float innerAngleBetweenCapEnds = ((endAngle - 90.0f) - (startAngle + 90.0f)) / 2.0f;
                float s1Length = (float) (thick / Math.cos(DEG2RAD * innerAngleBetweenCapEnds));

                // As `startAngle` and `endAngle` draw more of a circle, S1 goes further out from the center
                // It can go so far that it is outside of the circle, by a lot
                // This case needs to be detected and handled
                // If S1 is within the circle, nothing special needs to happen
                // But, if S1 is outside of the circle, we need to find the two points (C0 and C3) where
                // the line segments C0->C1 and C0->C3 intersect the circle outline,
                // using the same method we used to find C1 and C4
                if((innerAngleBetweenCapEnds < 90.0f) && (s1Length <= innerRadius)) {
                    // S1 is inside of the circle

                    float betweenStartAndEndAngle = (endAngle + startAngle) / 2.0f;
                    c0 = new Vector2(center.x + Math.cos(DEG2RAD * betweenStartAndEndAngle) * s1Length, center.y + Math.sin(DEG2RAD * betweenStartAndEndAngle) * s1Length);
                    c3 = c0;

                    p1 = new Vector2(c1.x - center.x, c1.y - center.y);
                    p2 = new Vector2(c0.x - center.x, c0.y - center.y);

                    // Copied from "raymath.h" Vector2Angle()
                    float dot = p1.x * p2.x + p1.y * p2.y;
                    float det = p1.x * p2.y - p1.y * p2.x;
                    float c1ToS1Angle = (float) Math.atan2(det, dot);

                    // If C1 and C4 are on the wrong side of S1, the whole circle sector is covered
                    if(c1ToS1Angle < 0.0f) {
                        DrawCircleSector(center, radius, startAngle, endAngle, segments, color);
                        return;
                    }
                }
                else {
                    // S1 is outside of the circle

                    if(endAngle - startAngle <= 180.0f) {
                        DrawCircleSector(center, radius, startAngle, endAngle, segments, color);
                        return;
                    }

                    s1OutsideOfCircle = true;

                    stepsBeforeC0 = (int) ((180.0f + RAD2DEG * Math.sin(thick / -innerRadius)) / stepLength);

                    // Reuse the code for finding C1 and C4 to find C0 and C3

                    float vertexAngleBeforeC0 = stepLength * (float) stepsBeforeC0;
                    float vertexAngleAfterC0 = stepLength * ((float) (stepsBeforeC0 + 1));

                    p1 = new Vector2(Math.cos(DEG2RAD * vertexAngleBeforeC0) * innerRadius, Math.sin(DEG2RAD * vertexAngleBeforeC0) * innerRadius);
                    p2 = new Vector2(Math.cos(DEG2RAD * vertexAngleAfterC0) * innerRadius, Math.sin(DEG2RAD * vertexAngleAfterC0) * innerRadius);

                    t = (p1.y - thick) / (p1.y - p2.y);

                    vertexBeforeCap1Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + vertexAngleBeforeC0)) * innerRadius, center.y + Math.sin(DEG2RAD * (startAngle + vertexAngleBeforeC0)) * innerRadius);
                    vertexAfterCap1Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + vertexAngleAfterC0)) * innerRadius, center.y + Math.sin(DEG2RAD * (startAngle + vertexAngleAfterC0)) * innerRadius);

                    c0.x = vertexBeforeCap1Vertex.x + (vertexAfterCap1Vertex.x - vertexBeforeCap1Vertex.x) * t;
                    c0.y = vertexBeforeCap1Vertex.y + (vertexAfterCap1Vertex.y - vertexBeforeCap1Vertex.y) * t;

                    vertexBeforeCap2Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - vertexAngleBeforeC0)) * innerRadius, center.y + Math.sin(DEG2RAD * (endAngle - vertexAngleBeforeC0)) * innerRadius);
                    vertexAfterCap2Vertex = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - vertexAngleAfterC0)) * innerRadius, center.y + Math.sin(DEG2RAD * (endAngle - vertexAngleAfterC0)) * innerRadius);

                    c3.x = vertexBeforeCap2Vertex.x + (vertexAfterCap2Vertex.x - vertexBeforeCap2Vertex.x) * t;
                    c3.y = vertexBeforeCap2Vertex.y + (vertexAfterCap2Vertex.y - vertexBeforeCap2Vertex.y) * t;
                }
            }
            else {
                float outerAngleBetweenCapEnds = ((endAngle + 90.0f) - (startAngle - 90.0f)) / 2.0f;
                float s1Length = (float) (thick / Math.cos(DEG2RAD * outerAngleBetweenCapEnds));
                float betweenStartAndEndAngle = 180.0f + (endAngle + startAngle) / 2.0f;
                c0 = new Vector2(center.x + Math.cos(DEG2RAD * betweenStartAndEndAngle) * s1Length, center.y + Math.sin(DEG2RAD * betweenStartAndEndAngle) * s1Length);
                c3 = c0;

                c2 = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * outerRadius, center.y + Math.sin(DEG2RAD * startAngle) * outerRadius);
                c5 = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * outerRadius, center.y + Math.sin(DEG2RAD * endAngle) * outerRadius);

                // Change the frame of reference so that `center` is the origin and `startAngle` is 0 degrees

                Vector2 c0Translated = new Vector2(c0.x - center.x, c0.y - center.y);
                Vector2 circleVertex1 = new Vector2(c2.x - center.x, c2.y - center.y);
                Vector2 circleVertex2 = new Vector2(Math.cos(DEG2RAD * (startAngle + stepLength)) * outerRadius, Math.sin(DEG2RAD * (startAngle + stepLength)) * outerRadius);

                // Copied from "raymath.h" Vector2Rotate()
                float tempX = c0Translated.x;
                c0Translated.x = (float) (Math.cos(-DEG2RAD * startAngle) * tempX - Math.sin(-DEG2RAD * startAngle) * c0Translated.y);
                c0Translated.y = (float) (Math.sin(-DEG2RAD * startAngle) * tempX + Math.cos(-DEG2RAD * startAngle) * c0Translated.y);

                tempX = circleVertex1.x;
                circleVertex1.x = (float) (Math.cos(-DEG2RAD * startAngle) * tempX - Math.sin(-DEG2RAD * startAngle) * circleVertex1.y);
                circleVertex1.y = (float) (Math.sin(-DEG2RAD * startAngle) * tempX + Math.cos(-DEG2RAD * startAngle) * circleVertex1.y);

                tempX = circleVertex2.x;
                circleVertex2.x = (float) (Math.cos(-DEG2RAD * startAngle) * tempX - Math.sin(-DEG2RAD * startAngle) * circleVertex2.y);
                circleVertex2.y = (float) (Math.sin(-DEG2RAD * startAngle) * tempX + Math.cos(-DEG2RAD * startAngle) * circleVertex2.y);

                // Figure out the line that `circleVertex1` and `circleVertex2` are on
                float rise = circleVertex1.y - circleVertex2.y;
                float run = circleVertex1.x - circleVertex2.x;
                // Get where that line intersects the horizontal line that `c0Translated` is on
                float c1Rise = c0Translated.y - circleVertex1.y;
                float c1Run = (c1Rise / rise) * run;
                float c1DistanceFromC0 = (circleVertex1.x + c1Run) - c0Translated.x;

                c1 = new Vector2(c0.x + Math.cos(DEG2RAD * startAngle) * c1DistanceFromC0, c0.y + Math.sin(DEG2RAD * startAngle) * c1DistanceFromC0);
                c4 = new Vector2(c0.x + Math.cos(DEG2RAD * endAngle) * c1DistanceFromC0, c0.y + Math.sin(DEG2RAD * endAngle) * c1DistanceFromC0);

                if(c1DistanceFromC0 < 0.0f) {
                    // The caps are intersecting each other

                    Vector2 circleVertex3 = new Vector2(c5.x - center.x, c5.y - center.y);
                    Vector2 circleVertex4 = new Vector2(Math.cos(DEG2RAD * (endAngle - stepLength)) * outerRadius, Math.sin(DEG2RAD * (endAngle - stepLength)) * outerRadius);

                    tempX = circleVertex3.x;
                    circleVertex3.x = (float) (Math.cos(-DEG2RAD * startAngle) * tempX - Math.sin(-DEG2RAD * startAngle) * circleVertex3.y);
                    circleVertex3.y = (float) (Math.sin(-DEG2RAD * startAngle) * tempX + Math.cos(-DEG2RAD * startAngle) * circleVertex3.y);

                    tempX = circleVertex4.x;
                    circleVertex4.x = (float) (Math.cos(-DEG2RAD * startAngle) * tempX - Math.sin(-DEG2RAD * startAngle) * circleVertex4.y);
                    circleVertex4.y = (float) (Math.sin(-DEG2RAD * startAngle) * tempX + Math.cos(-DEG2RAD * startAngle) * circleVertex4.y);

                    // `startAngle` is 0 degrees within this frame of reference,
                    // so C1 just goes horizontally out from C0
                    Vector2 c1Translated = new Vector2(c0Translated.x + c1DistanceFromC0, c0Translated.y);

                    // Make `circleVertex2` the origin
                    circleVertex1.x -= circleVertex2.x;
                    circleVertex1.y -= circleVertex2.y;
                    circleVertex3.x -= circleVertex2.x;
                    circleVertex3.y -= circleVertex2.y;
                    circleVertex4.x -= circleVertex2.x;
                    circleVertex4.y -= circleVertex2.y;
                    c1Translated.x -= circleVertex2.x;
                    c1Translated.y -= circleVertex2.y;

                    // Make the line between `circleVertex1` and `circleVertex2` a horizontal line
                    float theta = (float) Math.atan2(circleVertex1.y, circleVertex1.x);

                    // Copied from "raymath.h" Vector2Rotate()
                    tempX = circleVertex1.x;
                    circleVertex1.x = (float) (Math.cos(-theta) * tempX - Math.sin(-theta) * circleVertex1.y);
                    circleVertex1.y = (float) (Math.sin(-theta) * tempX + Math.cos(-theta) * circleVertex1.y);

                    tempX = circleVertex3.x;
                    circleVertex3.x = (float) (Math.cos(-theta) * tempX - Math.sin(-theta) * circleVertex3.y);
                    circleVertex3.y = (float) (Math.sin(-theta) * tempX + Math.cos(-theta) * circleVertex3.y);

                    tempX = circleVertex4.x;
                    circleVertex4.x = (float) (Math.cos(-theta) * tempX - Math.sin(-theta) * circleVertex4.y);
                    circleVertex4.y = (float) (Math.sin(-theta) * tempX + Math.cos(-theta) * circleVertex4.y);

                    tempX = c1Translated.x;
                    c1Translated.x = (float) (Math.cos(-theta) * tempX - Math.sin(-theta) * c1Translated.y);
                    c1Translated.y = (float) (Math.sin(-theta) * tempX + Math.cos(-theta) * c1Translated.y);

                    // Find where the line that `circleVertex3` and `circleVertex4` are on would intersect the
                    // line segment defined by `circleVertex1` and `c1Translated`
                    rise = circleVertex3.y - circleVertex4.y;
                    run = circleVertex3.x - circleVertex4.x;
                    float targetRise = -circleVertex3.y;
                    float targetX = circleVertex3.x + (targetRise / rise) * run;

                    float t = (c1Translated.x - targetX) / (c1Translated.x - circleVertex1.x);

                    c1 = new Vector2(c1.x + (c2.x - c1.x) * t, c1.y + (c2.y - c1.y) * t);
                    c4 = c1;
                    c0 = c1;
                    c3 = c1;
                }

                // Swap vertices to correct the winding order
                Vector2 temp = c0;
                c0 = c2;
                c2 = temp;

                temp = c3;
                c3 = c5;
                c5 = temp;
            }
        }
        
        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            // Draw the circle outline
            for(int i = 0; i < segments; i++) {
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerRadius));

                angle += stepLength;
            }

            // Draw the caps
            if(showCapLines) {
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(c0.x, c0.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(c1.x, c1.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(c2.x, c2.y);


                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(center.x, center.y);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(c5.x, c5.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f(c4.x, c4.y);

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f(c3.x, c3.y);

                // Some extra work may be needed when `thick` is positive
                if(thick >= 0.0f) {
                    // Fill in the gaps between cap 1 and the circle outline and cap 2 and the circle outline
                    if(stepsBeforeC1 > 0) {
                        // Draw quads using pairs of vertices on the circle outline
                        angle = 0;
                        for(int i = 0; i < stepsBeforeC1 / 2; i++) {
                            // Cap1
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c1.x, c1.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + (angle + stepLength * 2.0f))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + (angle + stepLength * 2.0f))) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerRadius));

                            // Cap2
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c4.x, c4.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - (angle + stepLength * 2.0f))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - (angle + stepLength * 2.0f))) * innerRadius));

                            angle += stepLength * 2.0f;
                        }

                        // Draw the last segment if there's an odd number of them
                        if((stepsBeforeC1 % 2) == 1) {
                            // Cap1
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c1.x, c1.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(c1.x, c1.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerRadius));

                            // Cap2
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c4.x, c4.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(c4.x, c4.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius));
                        }
                    }

                    // Fill in the gap between C0, C3 and the circle outline
                    if(s1OutsideOfCircle) {
                        int verticesBetweenC0andC3 = (segments - stepsBeforeC0 * 2) - 1;

                        // No gap to fill
                        if(verticesBetweenC0andC3 == 0) {
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(c3.x, c3.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c0.x, c0.y);
                        }
                        // There's a gap to fill
                        else {
                            // Triangle touching C0
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius));

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(c0.x, c0.y);

                            // Triangle touching C3
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(center.x, center.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(c3.x, c3.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius));

                            // Triangles between the previous two
                            verticesBetweenC0andC3 -= 1;
                            angle = startAngle + stepLength * (stepsBeforeC0 + 1);
                            for(int i = 0; i < verticesBetweenC0andC3 / 2; i++) {
                                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                                context.rlgl.rlVertex2f(center.x, center.y);

                                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength * 2.0f)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength * 2.0f)) * innerRadius));

                                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

                                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));

                                angle += stepLength * 2.0f;
                            }

                            if((verticesBetweenC0andC3 % 2) == 1) {
                                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                                context.rlgl.rlVertex2f(center.x, center.y);

                                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                                context.rlgl.rlVertex2f(center.x, center.y);

                                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

                                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));
                            }
                        }
                    }
                }
            }
            context.rlgl.rlEnd();

            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            // Draw the circle outline
            for(int i = 0; i < segments; i++) {
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerRadius));

                angle += stepLength;
            }

            // Draw the caps
            if(showCapLines) {
                // Cap 1
                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f(c0.x, c0.y);
                context.rlgl.rlVertex2f(c1.x, c1.y);

                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f(c1.x, c1.y);
                context.rlgl.rlVertex2f(c2.x, c2.y);

                // Cap 2
                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f(c5.x, c5.y);
                context.rlgl.rlVertex2f(c4.x, c4.y);

                context.rlgl.rlVertex2f(center.x, center.y);
                context.rlgl.rlVertex2f(c4.x, c4.y);
                context.rlgl.rlVertex2f(c3.x, c3.y);

                // Some extra work may be needed when `thick` is positive
                if(thick >= 0.0f) {
                    // Fill in the gaps between cap 1 and the circle outline and cap 2 and the circle outline
                    if(stepsBeforeC1 > 0) {
                        angle = 0;
                        for(int i = 0; i < stepsBeforeC1; i++) {
                            // Cap 1
                            context.rlgl.rlVertex2f(c1.x, c1.y);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + (angle + stepLength))) * innerRadius));
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerRadius));

                            // Cap 2
                            context.rlgl.rlVertex2f(c4.x, c4.y);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerRadius));
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - (angle + stepLength))) * innerRadius));

                            angle += stepLength;
                        }
                    }

                    // Fill in the gap between C0, C3 and the circle outline
                    if(s1OutsideOfCircle) {
                        int verticesBetweenC0andC3 = (segments - stepsBeforeC0 * 2) - 1;

                        // No gap to fill
                        if(verticesBetweenC0andC3 == 0) {
                            context.rlgl.rlVertex2f(center.x, center.y);
                            context.rlgl.rlVertex2f(c3.x, c3.y);
                            context.rlgl.rlVertex2f(c0.x, c0.y);
                        }
                        // There's a gap to fill
                        else {
                            // Triangle touching C0
                            context.rlgl.rlVertex2f(center.x, center.y);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius));
                            context.rlgl.rlVertex2f(c0.x, c0.y);

                            // Triangle touching C3
                            context.rlgl.rlVertex2f(center.x, center.y);
                            context.rlgl.rlVertex2f(c3.x, c3.y);
                            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - stepLength * (float) (stepsBeforeC0 + 1))) * innerRadius));

                            // Triangles between the previous two
                            verticesBetweenC0andC3 -= 1;
                            angle = startAngle + stepLength * (stepsBeforeC0 + 1);
                            for(int i = 0; i < verticesBetweenC0andC3; i++) {
                                context.rlgl.rlVertex2f(center.x, center.y);
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));
                                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));

                                angle += stepLength;
                            }
                        }
                    }
                }
            }

            context.rlgl.rlEnd();
        }
    }
    
    /**
     * Draw circle outline
     *
     * @param centerX X coordinate of circle center
     * @param centerY Y coordinate of circle center
     * @param radius  length of circle radius
     * @param color   color to draw circle outline
     */
    public void DrawCircleLines(int centerX, int centerY, float radius, Color color) {
        DrawCircleLinesV(new Vector2(centerX, centerY), radius, color);
    }

    /**
     * Draw circle outline
     *
     * @param center X, Y coordinate of circle center
     * @param radius  length of circle radius
     * @param color   color to draw circle outline
     */
    public void DrawCircleLinesV(Vector2 center, float radius, Color color) {
        context.rlgl.rlCheckRenderBatchLimit(2*36);

        context.rlgl.rlBegin(RL_LINES);
        context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

        // NOTE: Circle outline is drawn pixel by pixel every degree (0 to 360)
        for(int i = 0; i < 360; i += 10) {
            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * i) * radius, center.y + (float) Math.sin(DEG2RAD * i) * radius);
            context.rlgl.rlVertex2f(center.x + (float) Math.cos(DEG2RAD * (i + 10)) * radius, center.y + (float) Math.sin(DEG2RAD * (i + 10)) * radius);
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw ellipse
     *
     * @param centerX X coordinate of ellipse center
     * @param centerY Y coordinate of ellipse center
     * @param radiusH length of horizontal radius
     * @param radiusV length of vertical radius
     * @param color   color to draw ellipse
     */
    public void DrawEllipse(int centerX, int centerY, float radiusH, float radiusV, Color color) {
        DrawEllipseV(new Vector2(centerX, centerY), radiusH, radiusV, color);
    }

    /**
     * Draw ellipse
     *
     * @param center (x, y) coordinate of ellipse center
     * @param radiusH length of horizontal radius
     * @param radiusV length of vertical radius
     * @param color   color to draw ellipse
     */
    public void DrawEllipseV(Vector2 center, float radiusH, float radiusV, Color color) {
        context.rlgl.rlBegin(RL_TRIANGLES);
        for(int i = 0; i < 360; i += 10) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f(center.x, center.y);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(i + 10))*radiusH), (float) (center.y + Math.sin(DEG2RAD*(i + 10))*radiusV));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*i)*radiusH), (float) (center.y + Math.sin(DEG2RAD*i)*radiusV));
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw ellipse outline
     *
     * @param centerX X coordinate of ellipse center
     * @param centerY Y coordinate of ellipse center
     * @param radiusH length of horizontal radius
     * @param radiusV length of vertical radius
     * @param color   color to draw ellipse
     */
    public void DrawEllipseLines(int centerX, int centerY, float radiusH, float radiusV, Color color) {
        DrawEllipseLinesV(new Vector2(centerX, centerY), radiusH, radiusV, color);
    }

    /**
     * Draw ellipse outline
     *
     * @param center (x, y) coordinate of ellipse center
     * @param radiusH length of horizontal radius
     * @param radiusV length of vertical radius
     * @param color   color to draw ellipse
     */
    public void DrawEllipseLinesV(Vector2 center, float radiusH, float radiusV, Color color) {
        context.rlgl.rlBegin(RL_LINES);
        for(int i = 0; i < 360; i += 10) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(i + 10))*radiusH), (float) (center.y + Math.sin(DEG2RAD*(i + 10))*radiusV));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*i)*radiusH), (float) (center.y + Math.sin(DEG2RAD*i)*radiusV));
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draw ellipse outline with thickness
     *
     * @param center (x, y) coordinate of ellipse center
     * @param radiusH length of horizontal radius
     * @param radiusV length of vertical radius
     * @param thick thickness of ellipse outline
     * @param color color to draw ellipse
     */
    public void DrawEllipseLinesEx(Vector2 center, float radiusH, float radiusV, float thick, Color color) {
        float outerRadiusH = radiusH;
        float innerRadiusH = radiusH - thick;
        float outerRadiusV = radiusV;
        float innerRadiusV = radiusV - thick;

        if (thick >= 0.0f) {
            // Just a filled-in ellipse
            if ((innerRadiusH <= 0.0f) || (innerRadiusV <= 0.0f)) {
                DrawEllipseV(center, radiusH, radiusV, color);
                return;
            }
        }
        else {
            // The outline is growing outside of the ellipse, so swap the inner and outer radius
            float tmp = outerRadiusH;
            outerRadiusH = innerRadiusH;
            innerRadiusH = tmp;

            tmp = outerRadiusV;
            outerRadiusV = innerRadiusV;
            innerRadiusV = tmp;
        }

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            for(int i = 0; i < 360; i += 10) {
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * i) * innerRadiusH), (float) (center.y + Math.sin(DEG2RAD * i) * innerRadiusV));

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (i + 10)) * innerRadiusH), (float) (center.y + Math.sin(DEG2RAD * (i + 10)) * innerRadiusV));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (i + 10)) * outerRadiusH), (float) (center.y + Math.sin(DEG2RAD * (i + 10)) * outerRadiusV));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * i) * outerRadiusH), (float) (center.y + Math.sin(DEG2RAD * i) * outerRadiusV));
            }
            context.rlgl.rlEnd();

            context.rlgl.rlSetTexture(0);
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            for(int i = 0; i < 360; i += 10) {
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * i) * innerRadiusH), (float) (center.y + Math.sin(DEG2RAD * i) * innerRadiusV));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (i + 10)) * innerRadiusH), (float) (center.y + Math.sin(DEG2RAD * (i + 10)) * innerRadiusV));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (i + 10)) * outerRadiusH), (float) (center.y + Math.sin(DEG2RAD * (i + 10)) * outerRadiusV));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * i) * innerRadiusH), (float) (center.y + Math.sin(DEG2RAD * i) * innerRadiusV));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (i + 10)) * outerRadiusH), (float) (center.y + Math.sin(DEG2RAD * (i + 10)) * outerRadiusV));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * i) * outerRadiusH), (float) (center.y + Math.sin(DEG2RAD * i) * outerRadiusV));
            }
            context.rlgl.rlEnd();
        }
    }
    
    /**
     * Draw ring
     *
     * @param center      X, Y coordinate for ring center
     * @param innerRadius length of inner radius
     * @param outerRadius length of outer radius
     * @param startAngle  angle to begin drawing
     * @param endAngle    angle to stop drawing
     * @param segments    number of segments
     * @param color       color to draw ring
     */
    public void DrawRing(Vector2 center, float innerRadius, float outerRadius, float startAngle, float endAngle, int segments, Color color) {
        if(startAngle == endAngle) {
            return;
        }

        // Function expects (outerRadius > innerRadius)
        if(outerRadius < innerRadius) {
            float tmp = outerRadius;
            outerRadius = innerRadius;
            innerRadius = tmp;

            if(outerRadius <= 0.0f) {
                outerRadius = 0.1f;
            }
        }

        // Function expects (endAngle > startAngle)
        if(endAngle < startAngle) {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        int minSegments = (int)Math.ceil((endAngle - startAngle)/90);

        if(segments < minSegments) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / outerRadius, 2) - 1);
            segments = (int) ((endAngle - startAngle) * Math.ceil(2 * PI / th) / 360);

            if(segments <= 0) {
                segments = minSegments;
            }
        }

        // Not a ring
        if(innerRadius <= 0.0f) {
            DrawCircleSector(center, outerRadius, startAngle, endAngle, segments, color);
            return;
        }

        float stepLength = (endAngle - startAngle) / (float) segments;
        float angle = startAngle;

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);
            for(int i = 0; i < segments; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x +  Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y +  Math.sin(DEG2RAD * angle) * outerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x +  Math.cos(DEG2RAD * (angle + stepLength)) * outerRadius), (float) (center.y +  Math.sin(DEG2RAD * (angle + stepLength)) * outerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x +  Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y +  Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width)/texShapes.width, (shapeRect.y + shapeRect.height)/texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*outerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*outerRadius));

                angle += stepLength;
            }
            context.rlgl.rlEnd();
            context.rlgl.rlSetTexture(0);
        }
        else{
            context.rlgl.rlCheckRenderBatchLimit(6*segments);

            context.rlgl.rlBegin(RL_TRIANGLES);
            for(int i = 0; i < segments; i++) {
                context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*innerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*innerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*outerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*outerRadius));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*innerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*innerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*(angle + stepLength))*outerRadius), (float) (center.y + Math.sin(DEG2RAD*(angle + stepLength))*outerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD*angle)*outerRadius), (float) (center.y + Math.sin(DEG2RAD*angle)*outerRadius));
                angle += stepLength;
            }
            context.rlgl.rlEnd();
        }
    }

    /**
     * Draw ring outline
     *
     * @param center      X, Y coordinate for ring center
     * @param innerRadius length of inner radius
     * @param outerRadius length of outer radius
     * @param startAngle  angle to begin drawing
     * @param endAngle    angle to stop drawing
     * @param segments    number of segments
     * @param color       color to draw ring
     */
    public void DrawRingLines(Vector2 center, float innerRadius, float outerRadius, float startAngle, float endAngle, int segments, Color color) {
        if(startAngle == endAngle) {
            return;
        }

        // Function expects (outerRadius > innerRadius)
        if(outerRadius < innerRadius) {
            float tmp = outerRadius;
            outerRadius = innerRadius;
            innerRadius = tmp;

            if(outerRadius <= 0.0f) {
                outerRadius = 0.1f;
            }
        }

        // Function expects (endAngle > startAngle)
        if(endAngle < startAngle) {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        int minSegments = (int)Math.ceil((endAngle - startAngle)/90);

        if(segments < minSegments) {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2 * Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE / outerRadius, 2) - 1);
            segments = (int) ((endAngle - startAngle) * Math.ceil(2 * PI / th) / 360);

            if(segments <= 0) {
                segments = minSegments;
            }
        }

        if(innerRadius <= 0.0f) {
            DrawCircleSectorLines(center, outerRadius, startAngle, endAngle, segments, color);
            return;
        }

        float stepLength = (endAngle - startAngle) / (float) segments;
        float angle = startAngle;

        boolean showCapLines = true;
        int limit = 4 * (segments + 1);
        if((endAngle - startAngle) % 360 == 0) {
            limit = 4 * segments;
            showCapLines = false;
        }

        context.rlgl.rlCheckRenderBatchLimit(limit);

        context.rlgl.rlBegin(RL_LINES);
        if(showCapLines) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));
        }

        for(int i = 0; i < segments; i++) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerRadius));

            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerRadius));

            angle += stepLength;
        }

        if(showCapLines) {
            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerRadius));
            context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerRadius));
        }
        context.rlgl.rlEnd();
    }

    /**
     * Draws the outline of a ring or ring sector with the specified line thickness
     *
     * @param center the center position of the ring
     * @param innerRadius the inner radius of the ring
     * @param outerRadius the outer radius of the ring
     * @param startAngle the starting angle of the ring sector, in degrees
     * @param endAngle the ending angle of the ring sector, in degrees
     * @param segments the number of segments used to approximate the arc
     * @param thick the thickness of the outline; positive values draw inward and negative values draw outward
     * @param color the color used to draw the ring outline
     */
    void DrawRingLinesEx(Vector2 center, float innerRadius, float outerRadius, float startAngle, float endAngle, int segments, float thick, Color color)
    {
        if (startAngle == endAngle) return;

        // Function expects (outerRadius > innerRadius)
        if (outerRadius < innerRadius)
        {
            float tmp = outerRadius;
            outerRadius = innerRadius;
            innerRadius = tmp;
        }

        if (outerRadius <= 0.0f) return; // There's nothing to draw (also avoid div by zero)

        // Function expects (endAngle > startAngle)
        if (endAngle < startAngle)
        {
            // Swap values
            float tmp = startAngle;
            startAngle = endAngle;
            endAngle = tmp;
        }

        boolean showCapLines = true;
        // Drawing a whole circle, things get weird without limiting the circle to 360 degrees
        if (endAngle - startAngle >= 360.0f)
        {
            showCapLines = thick >= 0.0f;
            endAngle = startAngle + 360.0f;
        }

        int minSegments = (int)Math.ceil((endAngle - startAngle)/90);

        if (segments < minSegments)
        {
            // Calculate the maximum angle between segments based on the error rate (usually 0.5f)
            float th = (float) Math.acos(2*Math.pow(1 - SMOOTH_CIRCLE_ERROR_RATE/outerRadius, 2) - 1);
            segments = (int)Math.ceil((endAngle - startAngle)*(2*PI/th)/360.0f);

            if (segments <= 0) segments = minSegments;
        }

        float stepLength = (endAngle - startAngle)/(float)segments;

        // We are not drawing a circle, we are drawing an n-sided polygon
        // So, we need to adjust the outline thickness of the "circle" for it to look correct with fewer segments
        float apothem = (float) (outerRadius*Math.cos(DEG2RAD*((endAngle - startAngle)/2.0f)/segments));
        float radiusThick = thick*(outerRadius/apothem);

        // These names can be confusing, but they are useful
        // Since 2 rings are being drawn, there are 4 radiuses (or radii)
        // "Inner" means closer to the center, "outer" means farther from the center
        // Sorted from farthest to closest you get:
        //   1. outerOuterRadius (farthest)
        //   2. innerOuterRadius
        //   3. outerInnerRadius
        //   4. innerInnerRadius (closest)
        float innerOuterRadius = 0.0f;
        float outerOuterRadius = 0.0f;
        float innerInnerRadius = 0.0f;
        float outerInnerRadius = 0.0f;

        if (thick >= 0.0f)
        {
            innerRadius = Math.max(0.0f, innerRadius);

            // Just a filled-in ring
            if (radiusThick > (outerRadius - innerRadius)/2.0f)
            {
                DrawRing(center, innerRadius, outerRadius, startAngle, endAngle, segments, color);
                return;
            }

            innerInnerRadius = innerRadius;
            outerInnerRadius = innerInnerRadius + radiusThick;

            outerOuterRadius = outerRadius;
            innerOuterRadius = outerOuterRadius - radiusThick;
        }
        else
        {
            // Just a circle sector outline
            if (innerRadius <= 0.0f)
            {
                DrawCircleSectorLinesEx(center, outerRadius, startAngle, endAngle, segments, thick, color);
                return;
            }

            outerInnerRadius = innerRadius;
            innerInnerRadius = Math.max(0.0f, outerInnerRadius + radiusThick);

            innerOuterRadius = outerRadius;
            outerOuterRadius = innerOuterRadius - radiusThick;
        }

        // For positive `thick` values
        int stepsBeforeInner = 0;
        int stepsBeforeOuter = 0;
        float tInner = 0.0f;
        float tOuter = 0.0f;
        boolean innerAnglesCrossEachOther = false;

        // For negative `thick` values
        Vector2 cap1SecondInnerVertex = new Vector2();
        Vector2 cap1SecondOuterVertex = new Vector2();
        Vector2 cap2SecondInnerVertex = new Vector2();
        Vector2 cap2SecondOuterVertex = new Vector2();
        boolean capsIntersect = false;
        Vector2 capIntersectionVertex = new Vector2();

        if (showCapLines)
        {
            if (thick >= 0.0f)
            {
                // Get the angle of the arc that has `thick` length along the inner and outer radii
                float cap1InnerAngleEnd = RAD2DEG*(thick/outerInnerRadius);
                float cap1OuterAngleEnd = RAD2DEG*(thick/innerOuterRadius);

                // Just a filled-in ring
                if (endAngle - startAngle < cap1OuterAngleEnd*2.0f)
                {
                    DrawRing(center, innerRadius, outerRadius, startAngle, endAngle, segments, color);
                    return;
                }

                if (endAngle - startAngle < cap1InnerAngleEnd*2.0f) innerAnglesCrossEachOther = true;

                stepsBeforeInner = (int)(cap1InnerAngleEnd/stepLength);
                stepsBeforeOuter = (int)(cap1OuterAngleEnd/stepLength);

                // We need to find where `cap1InnerAngleEnd` intersects the edge defined
                // by `beforeInnerVertex` and `afterInnerVertex`
                //
                // We can make this easy by making `center` the origin (0, 0) and
                // making `cap1InnerAngleEnd` 0 degrees (a horizontal line)
                //
                // With that, we know these lines intersect when 'y' equals 0,
                // so we just need to solve for 't' (as in `Lerp(start, end, t)`)
                Vector2 beforeInnerVertex = new Vector2(Math.cos(DEG2RAD*((float)stepsBeforeInner*stepLength - cap1InnerAngleEnd))*outerInnerRadius, Math.sin(DEG2RAD*((float)stepsBeforeInner*stepLength - cap1InnerAngleEnd))*outerInnerRadius);
                Vector2 afterInnerVertex = new Vector2(Math.cos(DEG2RAD*((float)(stepsBeforeInner + 1)*stepLength - cap1InnerAngleEnd))*outerInnerRadius, Math.sin(DEG2RAD*((float)(stepsBeforeInner + 1)*stepLength - cap1InnerAngleEnd))*outerInnerRadius);
                tInner = beforeInnerVertex.y/(beforeInnerVertex.y - afterInnerVertex.y);

                // The same as above, but for the outer edge
                Vector2 beforeOuterVertex = new Vector2(Math.cos(DEG2RAD*((float)stepsBeforeOuter*stepLength - cap1OuterAngleEnd))*innerOuterRadius, Math.sin(DEG2RAD*((float)stepsBeforeOuter*stepLength - cap1OuterAngleEnd))*innerOuterRadius);
                Vector2 afterOuterVertex = new Vector2(Math.cos(DEG2RAD*((float)(stepsBeforeOuter + 1)*stepLength - cap1OuterAngleEnd))*innerOuterRadius, Math.sin(DEG2RAD*((float)(stepsBeforeOuter + 1)*stepLength - cap1OuterAngleEnd))*innerOuterRadius);
                tOuter = beforeOuterVertex.y/(beforeOuterVertex.y - afterOuterVertex.y);
            }
            else
            {
                // "Cap 1" is the outline on `startAngle` and "Cap 2" is the outline on `endAngle`

            /*
            A sketch to help make all this a little more understandable
            (This is an overly simplified representation of cap 1)

             I2[][][][][]O2  <- y = thick
             []          []
             []          []
             I0----------O0  <- angle = 0 degrees, y = 0
             []          []
             I1          O1  <- angle = stepLength

            Cap 2 is a mirror copy of cap 1, the inside and outside vertices switch sides

            We're using a frame of reference where `center` is (0, 0) and `startAngle` is 0 degrees

            I0 is `innerInnerRadius` distance from `center` at `starAngle`
            I1 is `innerInnerRadius` distance from `center` at `starAngle + stepLength`
            I2 goes out from I0 perpendicular to `startAngle`
            O0 is the same as I0, except using `outerOuterRadius` instead of `innerInnerRadius`
            O1 is the same as I1, except using `outerOuterRadius` instead of `innerInnerRadius`
            O2 is the same as I2, except goes out from O0

            The intersection cases between the caps edges are:
              1. No intersections, easy
              2. The I0->I2 and I2->O2 edges intersect between the caps
              3. The I0->I2 and O0->O2 edges intersect between the caps

            Notice that cap 1 and 2's I2->O2 and O0->O2 edges can't intersect at the same time,
            and, if there's any intersection, I0->I2 is one of the edges
            */

                Vector2 cap1O0 = new Vector2(outerOuterRadius, 0.0f);
                Vector2 cap1O1 = new Vector2(Math.cos(DEG2RAD*stepLength)*outerOuterRadius, Math.sin(DEG2RAD*stepLength)*outerOuterRadius);

                // Assuming a linear interpolation such as `value = Lerp(start, end, t)`
                // We can find O2 by getting its 't' between O1.y and O0.y (which is always greater than 1)
                // We can solve for `t` using `t = (start - value)/(start - end)`
                // Since we know `end = 0` we can simplify it to `t = (start - value)/start`
                tOuter = (cap1O1.y - thick)/cap1O1.y;
                Vector2 cap1O2 = new Vector2(cap1O1.x + (cap1O0.x - cap1O1.x)*tOuter, thick);

                //Vector2 cap1I0 = { innerInnerRadius, 0.0f }; // Not used

                float capLongEdgeLength = outerOuterRadius - innerInnerRadius;
                Vector2 cap1I2 = new Vector2(cap1O2.x - capLongEdgeLength, thick);

                Vector2 cap2O0 = new Vector2(Math.cos(DEG2RAD*(endAngle - startAngle))*outerOuterRadius, Math.sin(DEG2RAD*(endAngle - startAngle))*outerOuterRadius);
                Vector2 cap2O1 = new Vector2(Math.cos(DEG2RAD*(endAngle - startAngle - stepLength))*outerOuterRadius, Math.sin(DEG2RAD*(endAngle - startAngle - stepLength))*outerOuterRadius);
                Vector2 cap2O2 = new Vector2(cap2O1.x + (cap2O0.x - cap2O1.x)*tOuter, cap2O1.y + (cap2O0.y - cap2O1.y)*tOuter);

                Vector2 cap2I0 = new Vector2(Math.cos(DEG2RAD*(endAngle - startAngle))*innerInnerRadius, Math.sin(DEG2RAD*(endAngle - startAngle))*innerInnerRadius);
                Vector2 cap2I2 = new Vector2(cap2O2.x - Math.cos(DEG2RAD*(endAngle - startAngle))*capLongEdgeLength, cap2O2.y - Math.sin(DEG2RAD*(endAngle - startAngle))*capLongEdgeLength);

                // The 't' of the intersection between I2 and O2 (`Lerp(I2, O2, t)`)
                float tCapLongEdgeCross = -1.0f;
                // Avoid division by zero
                if (cap2I2.y - cap2O2.y != 0.0f)
                {
                    // Find where the long edge of cap 2 intersects the long edge of cap 1
                    tCapLongEdgeCross = (cap2I2.y - thick)/(cap2I2.y - cap2O2.y);
                    if ((tCapLongEdgeCross >= 0.0f) && (tCapLongEdgeCross <= 1.0f)) capsIntersect = true;
                }

                // Rotate the frame of reference so that cap 1's I0->I2 edge is a vertical line
                float rotateBy = -DEG2RAD*stepLength/2.0f;

                // Copied from "raymath.h" Vector2Rotate()
                // Though we only use the x axis, so we ignore the y axis
                float cosres = (float) Math.cos(rotateBy);
                float sinres = (float) Math.sin(rotateBy);

                cap1I2.x = cap1I2.x*cosres - cap1I2.y*sinres;
                cap1O2.x = cap1O2.x*cosres - cap1O2.y*sinres;
                cap2I0.x = cap2I0.x*cosres - cap2I0.y*sinres;
                cap2I2.x = cap2I2.x*cosres - cap2I2.y*sinres;
                cap2O0.x = cap2O0.x*cosres - cap2O0.y*sinres;
                cap2O2.x = cap2O2.x*cosres - cap2O2.y*sinres;

                // The 't' of the intersection between I0 and I2 (`Lerp(I0, I2, t)`)
                float tCrossInner = -1.0f;
                // Avoid division by zero
                if (cap2I0.x - cap2I2.x != 0.0f) tCrossInner = (cap2I0.x - cap1I2.x)/(cap2I0.x - cap2I2.x);
                // Make sure `tCrossInner` is 0 when it should be (mitigate floating-point rounding woes)
                if (innerInnerRadius <= 0.0f) tCrossInner = 0.0f;

                // The 't' of the intersection between O0 and O2 (`Lerp(O0, O2, t)`)
                float tCrossOuter = -1.0f;
                // Avoid division by zero
                if (cap2O0.x - cap2O2.x != 0.0f) tCrossOuter = (cap2O0.x - cap1O2.x)/(cap2O0.x - cap2O2.x);

                // With our additional information, calculate the vertices we need
                // outside of our modified frame of reference

                cap1O0 = new Vector2(center.x + Math.cos(DEG2RAD*startAngle)*outerOuterRadius, center.y + Math.sin(DEG2RAD*startAngle)*outerOuterRadius);
                cap1O1 = new Vector2(center.x + Math.cos(DEG2RAD*(startAngle + stepLength))*outerOuterRadius, center.y + Math.sin(DEG2RAD*(startAngle + stepLength))*outerOuterRadius);
                cap1O2 = new Vector2(cap1O1.x + (cap1O0.x - cap1O1.x)*tOuter, cap1O1.y + (cap1O0.y - cap1O1.y)*tOuter);

                cap2O0 = new Vector2(center.x + Math.cos(DEG2RAD*endAngle)*outerOuterRadius, center.y + Math.sin(DEG2RAD*endAngle)*outerOuterRadius);
                cap2O1 = new Vector2(center.x + Math.cos(DEG2RAD*(endAngle - stepLength))*outerOuterRadius, center.y + Math.sin(DEG2RAD*(endAngle - stepLength))*outerOuterRadius);
                cap2O2 = new Vector2(cap2O1.x + (cap2O0.x - cap2O1.x)*tOuter, cap2O1.y + (cap2O0.y - cap2O1.y)*tOuter);

                //cap1I0 = (Vector2){ center.x + Math.cos(DEG2RAD*startAngle)*innerInnerRadius, center.y + Math.sin(DEG2RAD*startAngle)*innerInnerRadius };
                cap1I2 = new Vector2(cap1O2.x - Math.cos(DEG2RAD*startAngle)*capLongEdgeLength, cap1O2.y - Math.sin(DEG2RAD*startAngle)*capLongEdgeLength);

                cap2I0 = new Vector2(center.x + Math.cos(DEG2RAD*endAngle)*innerInnerRadius, center.y + Math.sin(DEG2RAD*endAngle)*innerInnerRadius);
                cap2I2 = new Vector2(cap2O2.x - Math.cos(DEG2RAD*endAngle)*capLongEdgeLength, cap2O2.y - Math.sin(DEG2RAD*endAngle)*capLongEdgeLength);

                if (capsIntersect) {
                    capIntersectionVertex = new Vector2(cap2I2.x + (cap2O2.x - cap2I2.x)*tCapLongEdgeCross, cap2I2.y + (cap2O2.y - cap2I2.y)*tCapLongEdgeCross);

                    cap2I2 = new Vector2(cap2I0.x + (cap2I2.x - cap2I0.x)*tCrossInner, cap2I0.y + (cap2I2.y - cap2I0.y)*tCrossInner);
                    cap1I2 = cap2I2;
                }
                else if ((tCrossOuter >= 0.0f) && (tCrossOuter <= 1.0f)) {
                    cap2O2 = new Vector2(cap2O0.x + (cap2O2.x - cap2O0.x)*tCrossOuter, cap2O0.y + (cap2O2.y - cap2O0.y)*tCrossOuter);
                    cap1O2 = cap2O2;

                    cap2I2 = new Vector2(cap2I0.x + (cap2I2.x - cap2I0.x)*tCrossInner, cap2I0.y + (cap2I2.y - cap2I0.y)*tCrossInner);
                    cap1I2 = cap2I2;
                }

                cap1SecondInnerVertex = cap1I2;
                cap1SecondOuterVertex = cap1O2;
                cap2SecondInnerVertex = cap2I2;
                cap2SecondOuterVertex = cap2O2;
            }
        }

        float angle = startAngle;

        if(SUPPORT_QUADS_DRAW_MODE) {
            context.rlgl.rlSetTexture(GetShapesTexture().id);
            Rectangle shapeRect = GetShapesTextureRectangle();

            context.rlgl.rlBegin(RL_QUADS);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            for(int i = 0; i < segments; i++) {
                // `innerRadius` outline
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerInnerRadius));

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerInnerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerInnerRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerInnerRadius));

                // `outerRadius` outline
                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerOuterRadius));

                context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerOuterRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerOuterRadius));

                context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerOuterRadius));

                angle += stepLength;
            }

            if(showCapLines) {
                if(thick >= 0.0f) {
                    angle = 0.0f;

                    for(int i = 0; i < stepsBeforeOuter; i++) {
                        // Cap 1
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerOuterRadius));

                        // Cap 2
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerOuterRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius));

                        angle += stepLength;
                    }

                    // We've already moved `stepsBeforeOuter` steps from each end
                    int totalStepsLeft = segments - stepsBeforeOuter * 2;
                    int innerStepsLeft = stepsBeforeInner - stepsBeforeOuter;

                    // Cap 1
                    Vector2 cap1OuterVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerOuterRadius);
                    Vector2 cap1OuterVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius);
                    Vector2 cap1InnerVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + (float) innerStepsLeft * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + (float) innerStepsLeft * stepLength)) * outerInnerRadius);
                    Vector2 cap1InnerVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius);
                    Vector2 cap1InnerVertexEnd = new Vector2(cap1InnerVertexBeforeEnd.x + (cap1InnerVertexAfterEnd.x - cap1InnerVertexBeforeEnd.x) * tInner, cap1InnerVertexBeforeEnd.y + (cap1InnerVertexAfterEnd.y - cap1InnerVertexBeforeEnd.y) * tInner);
                    Vector2 cap1OuterVertexEnd = new Vector2(cap1OuterVertexBeforeEnd.x + (cap1OuterVertexAfterEnd.x - cap1OuterVertexBeforeEnd.x) * tOuter, cap1OuterVertexBeforeEnd.y + (cap1OuterVertexAfterEnd.y - cap1OuterVertexBeforeEnd.y) * tOuter);

                    // Cap 2
                    Vector2 cap2OuterVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerOuterRadius);
                    Vector2 cap2OuterVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius);
                    Vector2 cap2InnerVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - (float) innerStepsLeft * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - (float) innerStepsLeft * stepLength)) * outerInnerRadius);
                    Vector2 cap2InnerVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius);
                    Vector2 cap2InnerVertexEnd = new Vector2(cap2InnerVertexBeforeEnd.x + (cap2InnerVertexAfterEnd.x - cap2InnerVertexBeforeEnd.x) * tInner, cap2InnerVertexBeforeEnd.y + (cap2InnerVertexAfterEnd.y - cap2InnerVertexBeforeEnd.y) * tInner);
                    Vector2 cap2OuterVertexEnd = new Vector2(cap2OuterVertexBeforeEnd.x + (cap2OuterVertexAfterEnd.x - cap2OuterVertexBeforeEnd.x) * tOuter, cap2OuterVertexBeforeEnd.y + (cap2OuterVertexAfterEnd.y - cap2OuterVertexBeforeEnd.y) * tOuter);

                    int stepsCount = (innerAnglesCrossEachOther) ? totalStepsLeft / 2 : innerStepsLeft;

                    // Iterate over pairs of steps
                    for(int i = 0; i < stepsCount / 2; i++) {
                        // Cap 1
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength * 2.0f)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength * 2.0f)) * outerInnerRadius));

                        // Cap 2
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength * 2.0f)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength * 2.0f)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));

                        angle += stepLength * 2.0f;
                    }

                    // Handle the last step if there's an odd amount
                    if((stepsCount % 2) == 1) {
                        // Cap 1
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius));

                        // Cap 2
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius));

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));

                        angle += stepLength;
                    }

                    // When the inner angles coming from `startAngle` and `endAngle` cross each other,
                    // the `*innerVertexEnd` vertices go past each other and cause the geometry to intersect itself
                    if(innerAnglesCrossEachOther) {
                        // We need to find where the line defined by `cap1InnerVertexEnd` and `cap1OuterVertexEnd` intersects
                        // the line defined by `cap2InnerVertexEnd` and `cap2OuterVertexEnd`
                        // That point is then used instead to prevent the outline from intersecting itself

                        // Make `cap1InnerVertexEnd` the origin and the angle to `cap1OuterVertexEnd` 0 degrees
                        Vector2 tempCap1OuterVertexEnd = new Vector2(cap1OuterVertexEnd.x - cap1InnerVertexEnd.x, cap1OuterVertexEnd.y - cap1InnerVertexEnd.y);
                        Vector2 tempCap2InnerVertexEnd = new Vector2(cap2InnerVertexEnd.x - cap1InnerVertexEnd.x, cap2InnerVertexEnd.y - cap1InnerVertexEnd.y);
                        Vector2 tempCap2OuterVertexEnd = new Vector2(cap2OuterVertexEnd.x - cap1InnerVertexEnd.x, cap2OuterVertexEnd.y - cap1InnerVertexEnd.y);

                        float rotateBy = (float) -Math.atan2(tempCap1OuterVertexEnd.y, tempCap1OuterVertexEnd.x);
                        // We only need the y coordinates, so only rotate the y coordinates
                        float start = (float) (Math.sin(rotateBy) * tempCap2InnerVertexEnd.x + Math.cos(rotateBy) * tempCap2InnerVertexEnd.y);
                        float end = (float) (Math.sin(rotateBy) * tempCap2OuterVertexEnd.x + Math.cos(rotateBy) * tempCap2OuterVertexEnd.y);
                        float tCross = start / (start - end);

                        Vector2 intersection = new Vector2(cap2InnerVertexEnd.x + (cap2OuterVertexEnd.x - cap2InnerVertexEnd.x) * tCross, cap2InnerVertexEnd.y + (cap2OuterVertexEnd.y - cap2InnerVertexEnd.y) * tCross);

                        if((segments % 2) == 0) {
                            // There are an even number of segments (which means there's an odd number of vertices), so there's 1 vertex exactly in the middle

                            Vector2 middleInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius);

                            // Cap 1
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex.x, middleInnerVertex.y);

                            // Cap 2
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex.x, middleInnerVertex.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);
                        }
                        else {
                            // There are an odd number of segments (which means there's an even number of vertices), so there are 2 vertices in the middle

                            Vector2 middleInnerVertex1 = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius);
                            Vector2 middleInnerVertex2 = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius);

                            // Cap 1
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex1.x, middleInnerVertex1.y);

                            // Cap 2
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex2.x, middleInnerVertex2.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);

                            // Triangle between the caps
                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex1.x, middleInnerVertex1.y);

                            context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                            context.rlgl.rlVertex2f(middleInnerVertex2.x, middleInnerVertex2.y);
                        }
                    }
                    else {
                        // Cap 1
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap1InnerVertexBeforeEnd.x, cap1InnerVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap1InnerVertexEnd.x, cap1InnerVertexEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);

                        // Cap 2
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap2InnerVertexEnd.x, cap2InnerVertexEnd.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2InnerVertexBeforeEnd.x, cap2InnerVertexBeforeEnd.y);
                    }
                }
                else {
                    // Cap 1
                    Vector2 cap1FirstInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * innerInnerRadius, center.y + Math.sin(DEG2RAD * startAngle) * innerInnerRadius);
                    Vector2 cap1FirstOuterVertex = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * outerOuterRadius, center.y + Math.sin(DEG2RAD * startAngle) * outerOuterRadius);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f(cap1FirstInnerVertex.x, cap1FirstInnerVertex.y);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f(cap1FirstOuterVertex.x, cap1FirstOuterVertex.y);

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f(cap1SecondOuterVertex.x, cap1SecondOuterVertex.y);

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f(cap1SecondInnerVertex.x, cap1SecondInnerVertex.y);

                    // Cap 2
                    Vector2 cap2FirstInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * innerInnerRadius, center.y + Math.sin(DEG2RAD * endAngle) * innerInnerRadius);
                    Vector2 cap2FirstOuterVertex = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * outerOuterRadius, center.y + Math.sin(DEG2RAD * endAngle) * outerOuterRadius);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f(cap2FirstInnerVertex.x, cap2FirstInnerVertex.y);

                    context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f(cap2SecondInnerVertex.x, cap2SecondInnerVertex.y);

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                    context.rlgl.rlVertex2f(cap2SecondOuterVertex.x, cap2SecondOuterVertex.y);

                    context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                    context.rlgl.rlVertex2f(cap2FirstOuterVertex.x, cap2FirstOuterVertex.y);

                    if(capsIntersect) {
                        // Cap 1
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap1SecondInnerVertex.x, cap1SecondInnerVertex.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap1SecondInnerVertex.x, cap1SecondInnerVertex.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap1SecondOuterVertex.x, cap1SecondOuterVertex.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(capIntersectionVertex.x, capIntersectionVertex.y);

                        // Cap 2
                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2SecondInnerVertex.x, cap2SecondInnerVertex.y);

                        context.rlgl.rlTexCoord2f(shapeRect.x / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(capIntersectionVertex.x, capIntersectionVertex.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, shapeRect.y / texShapes.height);
                        context.rlgl.rlVertex2f(cap2SecondOuterVertex.x, cap2SecondOuterVertex.y);

                        context.rlgl.rlTexCoord2f((shapeRect.x + shapeRect.width) / texShapes.width, (shapeRect.y + shapeRect.height) / texShapes.height);
                        context.rlgl.rlVertex2f(cap2SecondInnerVertex.x, cap2SecondInnerVertex.y);
                    }
                }
            }
            context.rlgl.rlEnd();
        }
        else {
            context.rlgl.rlBegin(RL_TRIANGLES);

            context.rlgl.rlColor4ub(color.r, color.g, color.b, color.a);

            for(int i = 0; i < segments; i++) {
                // `innerRadius` outline
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerInnerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerInnerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerInnerRadius));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerInnerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerInnerRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerInnerRadius));

                // `outerRadius` outline
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerOuterRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * innerOuterRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerOuterRadius));

                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * angle) * outerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * angle) * outerOuterRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * innerOuterRadius));
                context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (angle + stepLength)) * outerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (angle + stepLength)) * outerOuterRadius));

                angle += stepLength;
            }

            if(showCapLines) {
                if(thick >= 0.0f) {
                    angle = 0.0f;

                    for(int i = 0; i < stepsBeforeOuter; i++) {
                        // Cap 1
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius));

                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerOuterRadius));

                        // Cap 2
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerOuterRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius));

                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius));

                        angle += stepLength;
                    }

                    // We've already moved `stepsBeforeOuter` steps from each end
                    int totalStepsLeft = segments - stepsBeforeOuter * 2;
                    int innerStepsLeft = stepsBeforeInner - stepsBeforeOuter;

                    // Cap 1
                    Vector2 cap1OuterVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * innerOuterRadius);
                    Vector2 cap1OuterVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * innerOuterRadius);
                    Vector2 cap1InnerVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + (float) innerStepsLeft * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + (float) innerStepsLeft * stepLength)) * outerInnerRadius);
                    Vector2 cap1InnerVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle + (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle + (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius);
                    Vector2 cap1InnerVertexEnd = new Vector2(cap1InnerVertexBeforeEnd.x + (cap1InnerVertexAfterEnd.x - cap1InnerVertexBeforeEnd.x) * tInner, cap1InnerVertexBeforeEnd.y + (cap1InnerVertexAfterEnd.y - cap1InnerVertexBeforeEnd.y) * tInner);
                    Vector2 cap1OuterVertexEnd = new Vector2(cap1OuterVertexBeforeEnd.x + (cap1OuterVertexAfterEnd.x - cap1OuterVertexBeforeEnd.x) * tOuter, cap1OuterVertexBeforeEnd.y + (cap1OuterVertexAfterEnd.y - cap1OuterVertexBeforeEnd.y) * tOuter);

                    // Cap 2
                    Vector2 cap2OuterVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle)) * innerOuterRadius);
                    Vector2 cap2OuterVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * innerOuterRadius);
                    Vector2 cap2InnerVertexBeforeEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - (float) innerStepsLeft * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - (float) innerStepsLeft * stepLength)) * outerInnerRadius);
                    Vector2 cap2InnerVertexAfterEnd = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle - (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle - (float) (innerStepsLeft + 1) * stepLength)) * outerInnerRadius);
                    Vector2 cap2InnerVertexEnd = new Vector2(cap2InnerVertexBeforeEnd.x + (cap2InnerVertexAfterEnd.x - cap2InnerVertexBeforeEnd.x) * tInner, cap2InnerVertexBeforeEnd.y + (cap2InnerVertexAfterEnd.y - cap2InnerVertexBeforeEnd.y) * tInner);
                    Vector2 cap2OuterVertexEnd = new Vector2(cap2OuterVertexBeforeEnd.x + (cap2OuterVertexAfterEnd.x - cap2OuterVertexBeforeEnd.x) * tOuter, cap2OuterVertexBeforeEnd.y + (cap2OuterVertexAfterEnd.y - cap2OuterVertexBeforeEnd.y) * tOuter);

                    int stepsCount = (innerAnglesCrossEachOther) ? totalStepsLeft / 2 : innerStepsLeft;

                    for(int i = 0; i < stepsCount; i++) {
                        // Cap 1
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (startAngle + angle + stepLength)) * outerInnerRadius));

                        // Cap 2
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle - stepLength)) * outerInnerRadius));
                        context.rlgl.rlVertex2f((float) (center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius), (float) (center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius));

                        angle += stepLength;
                    }

                    // When the inner angles coming from `startAngle` and `endAngle` cross each other,
                    // the `*innerVertexEnd` vertices go past each other and cause the geometry to intersect itself
                    if(innerAnglesCrossEachOther) {
                        // We need to find where the line defined by `cap1InnerVertexEnd` and `cap1OuterVertexEnd` intersects
                        // the line defined by `cap2InnerVertexEnd` and `cap2OuterVertexEnd`
                        // That point is then used instead to prevent the outline from intersecting itself

                        // Make `cap1InnerVertexEnd` the origin and the angle to `cap1OuterVertexEnd` 0 degrees
                        Vector2 tempCap1OuterVertexEnd = new Vector2(cap1OuterVertexEnd.x - cap1InnerVertexEnd.x, cap1OuterVertexEnd.y - cap1InnerVertexEnd.y);
                        Vector2 tempCap2InnerVertexEnd = new Vector2(cap2InnerVertexEnd.x - cap1InnerVertexEnd.x, cap2InnerVertexEnd.y - cap1InnerVertexEnd.y);
                        Vector2 tempCap2OuterVertexEnd = new Vector2(cap2OuterVertexEnd.x - cap1InnerVertexEnd.x, cap2OuterVertexEnd.y - cap1InnerVertexEnd.y);

                        float rotateBy = (float) -Math.atan2(tempCap1OuterVertexEnd.y, tempCap1OuterVertexEnd.x);
                        // We only need the y coordinates, so only rotate the y coordinates
                        float start = (float) (Math.sin(rotateBy) * tempCap2InnerVertexEnd.x + Math.cos(rotateBy) * tempCap2InnerVertexEnd.y);
                        float end = (float) (Math.sin(rotateBy) * tempCap2OuterVertexEnd.x + Math.cos(rotateBy) * tempCap2OuterVertexEnd.y);
                        float tCross = start / (start - end);

                        Vector2 intersection = new Vector2(cap2InnerVertexEnd.x + (cap2OuterVertexEnd.x - cap2InnerVertexEnd.x) * tCross, cap2InnerVertexEnd.y + (cap2OuterVertexEnd.y - cap2InnerVertexEnd.y) * tCross);

                        if(segments % 2 == 0) {
                            // There are an even number of segments (which means there's an odd number of vertices), so there's 1 vertex exactly in the middle

                            Vector2 middleInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius);

                            // Cap 1
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);
                            context.rlgl.rlVertex2f(middleInnerVertex.x, middleInnerVertex.y);

                            // Cap 2
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(middleInnerVertex.x, middleInnerVertex.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);
                        }
                        else {
                            // There are an odd number of segments (which means there's an even number of vertices), so there are 2 vertices in the middle
                            Vector2 middleInnerVertex1 = new Vector2(center.x + Math.cos(DEG2RAD * (startAngle + angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (startAngle + angle)) * outerInnerRadius);
                            Vector2 middleInnerVertex2 = new Vector2(center.x + Math.cos(DEG2RAD * (endAngle - angle)) * outerInnerRadius, center.y + Math.sin(DEG2RAD * (endAngle - angle)) * outerInnerRadius);

                            // Cap 1
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);

                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);
                            context.rlgl.rlVertex2f(middleInnerVertex1.x, middleInnerVertex1.y);

                            // Cap 2
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(middleInnerVertex2.x, middleInnerVertex2.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);

                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);
                            context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);

                            // Triangle between the caps
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(middleInnerVertex1.x, middleInnerVertex1.y);

                            context.rlgl.rlVertex2f(intersection.x, intersection.y);
                            context.rlgl.rlVertex2f(middleInnerVertex1.x, middleInnerVertex1.y);
                            context.rlgl.rlVertex2f(middleInnerVertex2.x, middleInnerVertex2.y);
                        }
                    }
                    else {
                        // Cap 1
                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f(cap1InnerVertexBeforeEnd.x, cap1InnerVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f(cap1InnerVertexEnd.x, cap1InnerVertexEnd.y);

                        context.rlgl.rlVertex2f(cap1OuterVertexBeforeEnd.x, cap1OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f(cap1InnerVertexEnd.x, cap1InnerVertexEnd.y);
                        context.rlgl.rlVertex2f(cap1OuterVertexEnd.x, cap1OuterVertexEnd.y);

                        // Cap 2
                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f(cap2OuterVertexEnd.x, cap2OuterVertexEnd.y);
                        context.rlgl.rlVertex2f(cap2InnerVertexEnd.x, cap2InnerVertexEnd.y);

                        context.rlgl.rlVertex2f(cap2OuterVertexBeforeEnd.x, cap2OuterVertexBeforeEnd.y);
                        context.rlgl.rlVertex2f(cap2InnerVertexEnd.x, cap2InnerVertexEnd.y);
                        context.rlgl.rlVertex2f(cap2InnerVertexBeforeEnd.x, cap2InnerVertexBeforeEnd.y);
                    }
                }
                else {
                    // Cap 1
                    Vector2 cap1FirstInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * innerInnerRadius, center.y + Math.sin(DEG2RAD * startAngle) * innerInnerRadius);
                    Vector2 cap1FirstOuterVertex = new Vector2(center.x + Math.cos(DEG2RAD * startAngle) * outerOuterRadius, center.y + Math.sin(DEG2RAD * startAngle) * outerOuterRadius);

                    context.rlgl.rlVertex2f(cap1FirstInnerVertex.x, cap1FirstInnerVertex.y);
                    context.rlgl.rlVertex2f(cap1FirstOuterVertex.x, cap1FirstOuterVertex.y);
                    context.rlgl.rlVertex2f(cap1SecondOuterVertex.x, cap1SecondOuterVertex.y);

                    context.rlgl.rlVertex2f(cap1FirstInnerVertex.x, cap1FirstInnerVertex.y);
                    context.rlgl.rlVertex2f(cap1SecondOuterVertex.x, cap1SecondOuterVertex.y);
                    context.rlgl.rlVertex2f(cap1SecondInnerVertex.x, cap1SecondInnerVertex.y);

                    // Cap 2
                    Vector2 cap2FirstInnerVertex = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * innerInnerRadius, center.y + Math.sin(DEG2RAD * endAngle) * innerInnerRadius);
                    Vector2 cap2FirstOuterVertex = new Vector2(center.x + Math.cos(DEG2RAD * endAngle) * outerOuterRadius, center.y + Math.sin(DEG2RAD * endAngle) * outerOuterRadius);

                    context.rlgl.rlVertex2f(cap2FirstInnerVertex.x, cap2FirstInnerVertex.y);
                    context.rlgl.rlVertex2f(cap2SecondInnerVertex.x, cap2SecondInnerVertex.y);
                    context.rlgl.rlVertex2f(cap2SecondOuterVertex.x, cap2SecondOuterVertex.y);

                    context.rlgl.rlVertex2f(cap2FirstInnerVertex.x, cap2FirstInnerVertex.y);
                    context.rlgl.rlVertex2f(cap2SecondOuterVertex.x, cap2SecondOuterVertex.y);
                    context.rlgl.rlVertex2f(cap2FirstOuterVertex.x, cap2FirstOuterVertex.y);

                    if(capsIntersect) {
                        // Cap 1
                        context.rlgl.rlVertex2f(cap1SecondInnerVertex.x, cap1SecondInnerVertex.y);
                        context.rlgl.rlVertex2f(cap1SecondOuterVertex.x, cap1SecondOuterVertex.y);
                        context.rlgl.rlVertex2f(capIntersectionVertex.x, capIntersectionVertex.y);

                        // Cap 2
                        context.rlgl.rlVertex2f(cap2SecondInnerVertex.x, cap2SecondInnerVertex.y);
                        context.rlgl.rlVertex2f(capIntersectionVertex.x, capIntersectionVertex.y);
                        context.rlgl.rlVertex2f(cap2SecondOuterVertex.x, cap2SecondOuterVertex.y);
                    }
                }
            }

            context.rlgl.rlEnd();
        }
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition - Splines functions
    //----------------------------------------------------------------------------------

    /**
     * Draw spline: linear, minimum 2 points
     * @param points Array of X, Y points
     * @param thick spline thickness in pixels
     * @param color spline color
     */
    public void DrawSplineLinear(Vector2[] points, float thick, Color color) {
        if (points.length < 2) {
            return;
        }

        if (SUPPORT_SPLINE_MITERS) {
            Vector2 prevNormal = new Vector2(-(points[1].y - points[0].y), (points[1].x - points[0].x));
            float prevLength = (float) Math.sqrt(prevNormal.x * prevNormal.x + prevNormal.y * prevNormal.y);

            if (prevLength > 0.0f) {
                prevNormal.x /= prevLength;
                prevNormal.y /= prevLength;
            }
            else {
                prevNormal.x = 0.0f;
                prevNormal.y = 0.0f;
            }

            Vector2 prevRadius = new Vector2(0.5f * thick * prevNormal.x, 0.5f * thick * prevNormal.y);

            for (int i = 0; i < points.length - 1; i++) {
                Vector2 normal;

                if (i < points.length - 2) {
                    normal = new Vector2(-(points[i + 2].y - points[i + 1].y), (points[i + 2].x - points[i + 1].x));
                    float normalLength = (float) Math.sqrt(normal.x * normal.x + normal.y * normal.y);

                    if (normalLength > 0.0f) {
                        normal.x /= normalLength;
                        normal.y /= normalLength;
                    }
                    else {
                        normal.x = 0.0f;
                        normal.y = 0.0f;
                    }
                }
                else {
                    normal = prevNormal;
                }

                Vector2 radius = new Vector2(prevNormal.x + normal.x, prevNormal.y + normal.y);
                float radiusLength = (float) Math.sqrt(radius.x * radius.x + radius.y * radius.y);

                if (radiusLength > 0.0f) {
                    radius.x /= radiusLength;
                    radius.y /= radiusLength;
                }
                else {
                    radius.x = 0.0f;
                    radius.y = 0.0f;
                }

                float cosTheta = radius.x * normal.x + radius.y * normal.y;

                if (cosTheta != 0.0f) {
                    radius.x *= (thick * 0.5f / cosTheta);
                    radius.y *= (thick * 0.5f / cosTheta);
                }
                else {
                    radius.x = 0.0f;
                    radius.y = 0.0f;
                }

                Vector2[] strip ={
                    new Vector2(points[i].x - prevRadius.x, points[i].y - prevRadius.y),
                    new Vector2(points[i].x + prevRadius.x, points[i].y + prevRadius.y),
                    new Vector2(points[i + 1].x - radius.x, points[i + 1].y - radius.y),
                    new Vector2(points[i + 1].x + radius.x, points[i + 1].y + radius.y),
                };

                DrawTriangleStrip(strip, color);

                prevRadius = radius;
                prevNormal = normal;
            }
        }
        else {
            // !SUPPORT_SPLINE_MITERS

            Vector2 delta;
            float length = 0.0f;
            float scale = 0.0f;

            for (int i = 0; i < points.length - 1; i++) {
                delta = new Vector2(points[i + 1].x - points[i].x, points[i + 1].y - points[i].y);
                length = (float) Math.sqrt(delta.x * delta.x + delta.y * delta.y);

                if (length > 0) scale = thick / (2 * length);

                Vector2 radius = new Vector2(-scale * delta.y, scale * delta.x);
                Vector2[] strip ={
                    new Vector2(points[i].x - radius.x, points[i].y - radius.y),
                    new Vector2(points[i].x + radius.x, points[i].y + radius.y),
                    new Vector2(points[i + 1].x - radius.x, points[i + 1].y - radius.y),
                    new Vector2(points[i + 1].x + radius.x, points[i + 1].y + radius.y),
                };

                DrawTriangleStrip(strip, color);
            }
        }
    }

    /**
     * Draw spline: B-Spline, minimum 4 points
     * @param points
     * @param thick
     * @param color
     */
    public void DrawSplineBasis(Vector2[] points, float thick, Color color) {
        if (points.length < 4) {
            return;
        }

        float[] a = new float[4];
        float[] b = new float[4];
        float dy = 0.0f;
        float dx = 0.0f;
        float size = 0.0f;

        Vector2 currentPoint = new Vector2();
        Vector2 nextPoint = new Vector2();
        Vector2[] vertices = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];
        for (int i = 0; i < vertices.length; i++) {
            vertices[i] = new Vector2();
        }

        for (int i = 0; i < (points.length - 3); i++) {
            float t = 0.0f;
            Vector2 p1 = points[i], p2 = points[i + 1], p3 = points[i + 2], p4 = points[i + 3];

            a[0] = (-p1.x + 3.0f*p2.x - 3.0f*p3.x + p4.x)/6.0f;
            a[1] = (3.0f*p1.x - 6.0f*p2.x + 3.0f*p3.x)/6.0f;
            a[2] = (-3.0f*p1.x + 3.0f*p3.x)/6.0f;
            a[3] = (p1.x + 4.0f*p2.x + p3.x)/6.0f;

            b[0] = (-p1.y + 3.0f*p2.y - 3.0f*p3.y + p4.y)/6.0f;
            b[1] = (3.0f*p1.y - 6.0f*p2.y + 3.0f*p3.y)/6.0f;
            b[2] = (-3.0f*p1.y + 3.0f*p3.y)/6.0f;
            b[3] = (p1.y + 4.0f*p2.y + p3.y)/6.0f;

            currentPoint.x = a[3];
            currentPoint.y = b[3];

            if (i == 0) {
                DrawCircleV(currentPoint, thick/2.0f, color);   // Draw init line circle-cap
            }

            if (i > 0) {
                vertices[0].x = currentPoint.x + dy*size;
                vertices[0].y = currentPoint.y - dx*size;
                vertices[1].x = currentPoint.x - dy*size;
                vertices[1].y = currentPoint.y + dx*size;
            }

            for (int j = 1; j <= SPLINE_SEGMENT_DIVISIONS; j++) {
                t = ((float)j)/((float)SPLINE_SEGMENT_DIVISIONS);

                nextPoint.x = a[3] + t*(a[2] + t*(a[1] + t*a[0]));
                nextPoint.y = b[3] + t*(b[2] + t*(b[1] + t*b[0]));

                dy = nextPoint.y - currentPoint.y;
                dx = nextPoint.x - currentPoint.x;
                size = (float) (0.5f*thick/Math.sqrt(dx*dx+dy*dy));

                if ((i == 0) && (j == 1)) {
                    vertices[0].x = currentPoint.x + dy*size;
                    vertices[0].y = currentPoint.y - dx*size;
                    vertices[1].x = currentPoint.x - dy*size;
                    vertices[1].y = currentPoint.y + dx*size;
                }

                vertices[2*j + 1].x = nextPoint.x - dy*size;
                vertices[2*j + 1].y = nextPoint.y + dx*size;
                vertices[2*j].x = nextPoint.x + dy*size;
                vertices[2*j].y = nextPoint.y - dx*size;

                currentPoint = nextPoint;
            }

            DrawTriangleStrip(vertices, color);
        }

        // Cap circle drawing at the end of every segment
        DrawCircleV(currentPoint, thick/2.0f, color);
    }

    /**
     * Draw spline: Catmull-Rom, minimum 4 points
     * @param points
     * @param thick
     * @param color
     */
    public void DrawSplineCatmullRom(Vector2[] points, float thick, Color color) {
        if (points.length < 4) {
            return;
        }

        float dy = 0.0f;
        float dx = 0.0f;
        float size = 0.0f;

        Vector2 currentPoint = points[1];
        Vector2 nextPoint = new Vector2();
        Vector2[] vertices = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];
        for (int i = 0; i < vertices.length; i++) {
            vertices[i] = new Vector2();
        }
        
        DrawCircleV(currentPoint, thick/2.0f, color);   // Draw init line circle-cap

        for (int i = 0; i < (points.length - 3); i++) {
            float t = 0.0f;
            Vector2 p1 = points[i], p2 = points[i + 1], p3 = points[i + 2], p4 = points[i + 3];

            if (i > 0) {
                vertices[0].x = currentPoint.x + dy*size;
                vertices[0].y = currentPoint.y - dx*size;
                vertices[1].x = currentPoint.x - dy*size;
                vertices[1].y = currentPoint.y + dx*size;
            }

            for (int j = 1; j <= SPLINE_SEGMENT_DIVISIONS; j++) {
                t = ((float)j)/((float)SPLINE_SEGMENT_DIVISIONS);

                float q0 = (-1.0f*t*t*t) + (2.0f*t*t) + (-1.0f*t);
                float q1 = (3.0f*t*t*t) + (-5.0f*t*t) + 2.0f;
                float q2 = (-3.0f*t*t*t) + (4.0f*t*t) + t;
                float q3 = t*t*t - t*t;

                nextPoint.x = 0.5f*((p1.x*q0) + (p2.x*q1) + (p3.x*q2) + (p4.x*q3));
                nextPoint.y = 0.5f*((p1.y*q0) + (p2.y*q1) + (p3.y*q2) + (p4.y*q3));

                dy = nextPoint.y - currentPoint.y;
                dx = nextPoint.x - currentPoint.x;
                size = (float) ((0.5f*thick)/Math.sqrt(dx*dx + dy*dy));

                if ((i == 0) && (j == 1)) {
                    vertices[0].x = currentPoint.x + dy*size;
                    vertices[0].y = currentPoint.y - dx*size;
                    vertices[1].x = currentPoint.x - dy*size;
                    vertices[1].y = currentPoint.y + dx*size;
                }

                vertices[2*j + 1].x = nextPoint.x - dy*size;
                vertices[2*j + 1].y = nextPoint.y + dx*size;
                vertices[2*j].x = nextPoint.x + dy*size;
                vertices[2*j].y = nextPoint.y - dx*size;

                currentPoint = nextPoint;
            }

            DrawTriangleStrip(vertices, color);
        }

        // Cap circle drawing at the end of every segment
        DrawCircleV(currentPoint, thick/2.0f, color);
    }

    /**
     * Draw spline: Quadratic Bezier, minimum 3 points (1 control point): [p1, c2, p3, c4...]
     * @param points
     * @param thick
     * @param color
     */
    public void DrawSplineBezierQuadratic(Vector2[] points, float thick, Color color) {
        if (points.length >= 3) {
            for (int i = 0; i < points.length - 2; i += 2) {
                DrawSplineSegmentBezierQuadratic(points[i], points[i + 1], points[i + 2], thick, color);
            }

            // Cap circle drawing at the end of every segment
            // for (int i = 2; i < points.length - 2; i += 2) {
            //     DrawCircleV(points[i], thick/2.0f, color);
            // }
        }
    }

    /**
     * Draw spline: Cubic Bezier, minimum 4 points (2 control points): [p1, c2, c3, p4, c5, c6...]
     * @param points
     * @param thick
     * @param color
     */
    public void DrawSplineBezierCubic(Vector2[] points, float thick, Color color) {
        if (points.length >= 4)
        {
            for (int i = 0; i < points.length - 3; i += 3) {
                DrawSplineSegmentBezierCubic(points[i], points[i + 1], points[i + 2], points[i + 3], thick, color);
            }

            // Cap circle drawing at the end of every segment
            // for (int i = 3; i < points.length - 3; i += 3) {
            //     DrawCircleV(points[i], thick/2.0f, color);
            // }
        }
    }

    /**
     * Draw spline segment: Linear, 2 points
     * @param p1
     * @param p2
     * @param thick
     * @param color
     */
    public void DrawSplineSegmentLinear(Vector2 p1, Vector2 p2, float thick, Color color) {
        // NOTE: For the linear spline no subdivisions are used, only a single quad

        Vector2 delta = new Vector2(p2.x - p1.x, p2.y - p1.y);
        float length = (float) Math.sqrt(delta.x*delta.x + delta.y*delta.y);

        if ((length > 0) && (thick > 0)) {
            float scale = thick/(2*length);

            Vector2 radius = new Vector2(-scale*delta.y, scale*delta.x);
            Vector2[] strip = {
                new Vector2(p1.x - radius.x, p1.y - radius.y),
                new Vector2(p1.x + radius.x, p1.y + radius.y),
                new Vector2(p2.x - radius.x, p2.y - radius.y),
                new Vector2(p2.x + radius.x, p2.y + radius.y)
            };

            DrawTriangleStrip(strip, color);
        }
    }

    /**
     * Draw spline segment: B-Spline, 4 points
     * @param p1
     * @param p2
     * @param p3
     * @param p4
     * @param thick
     * @param color
     */
    public void DrawSplineSegmentBasis(Vector2 p1, Vector2 p2, Vector2 p3, Vector2 p4, float thick, Color color) {
        float step = 1.0f/SPLINE_SEGMENT_DIVISIONS;

        Vector2 currentPoint = new Vector2();
        Vector2 nextPoint = new Vector2();
        float t = 0.0f;

        Vector2[] points = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];
        for (int i = 0; i < points.length; i++) {
            points[i] = new Vector2();
        }

        float[] a = new float[4];
        float[] b = new float[4];

        a[0] = (-p1.x + 3*p2.x - 3*p3.x + p4.x)/6.0f;
        a[1] = (3*p1.x - 6*p2.x + 3*p3.x)/6.0f;
        a[2] = (-3*p1.x + 3*p3.x)/6.0f;
        a[3] = (p1.x + 4*p2.x + p3.x)/6.0f;

        b[0] = (-p1.y + 3*p2.y - 3*p3.y + p4.y)/6.0f;
        b[1] = (3*p1.y - 6*p2.y + 3*p3.y)/6.0f;
        b[2] = (-3*p1.y + 3*p3.y)/6.0f;
        b[3] = (p1.y + 4*p2.y + p3.y)/6.0f;

        currentPoint.x = a[3];
        currentPoint.y = b[3];

        for (int i = 0; i <= SPLINE_SEGMENT_DIVISIONS; i++) {
            t = step*(float)i;

            nextPoint.x = a[3] + t*(a[2] + t*(a[1] + t*a[0]));
            nextPoint.y = b[3] + t*(b[2] + t*(b[1] + t*b[0]));

            float dy = nextPoint.y - currentPoint.y;
            float dx = nextPoint.x - currentPoint.x;
            float size = (float) ((0.5f*thick)/Math.sqrt(dx*dx + dy*dy));

            if (i == 1) {
                points[0].x = currentPoint.x + dy*size;
                points[0].y = currentPoint.y - dx*size;
                points[1].x = currentPoint.x - dy*size;
                points[1].y = currentPoint.y + dx*size;
            }

            points[2*i + 1].x = nextPoint.x - dy*size;
            points[2*i + 1].y = nextPoint.y + dx*size;
            points[2*i].x = nextPoint.x + dy*size;
            points[2*i].y = nextPoint.y - dx*size;

            currentPoint = nextPoint;
        }

        DrawTriangleStrip(points, color);
    }

    /**
     * Draw spline segment: Catmull-Rom, 4 points
     * @param p1
     * @param p2
     * @param p3
     * @param p4
     * @param thick
     * @param color
     */
    public void DrawSplineSegmentCatmullRom(Vector2 p1, Vector2 p2, Vector2 p3, Vector2 p4, float thick, Color color) {
        float step = 1.0f/SPLINE_SEGMENT_DIVISIONS;

        Vector2 currentPoint = p1;
        Vector2 nextPoint = new Vector2();
        float t = 0.0f;

        Vector2[] points = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];

        for (int i = 0; i <= SPLINE_SEGMENT_DIVISIONS; i++) {
            t = step*(float)i;

            float q0 = (-1*t*t*t) + (2*t*t) + (-1*t);
            float q1 = (3*t*t*t) + (-5*t*t) + 2;
            float q2 = (-3*t*t*t) + (4*t*t) + t;
            float q3 = t*t*t - t*t;

            nextPoint.x = 0.5f*((p1.x*q0) + (p2.x*q1) + (p3.x*q2) + (p4.x*q3));
            nextPoint.y = 0.5f*((p1.y*q0) + (p2.y*q1) + (p3.y*q2) + (p4.y*q3));

            float dy = nextPoint.y - currentPoint.y;
            float dx = nextPoint.x - currentPoint.x;
            float size = (float) ((0.5f*thick)/Math.sqrt(dx*dx + dy*dy));

            if (i == 1) {
                points[0].x = currentPoint.x + dy*size;
                points[0].y = currentPoint.y - dx*size;
                points[1].x = currentPoint.x - dy*size;
                points[1].y = currentPoint.y + dx*size;
            }

            points[2*i + 1].x = nextPoint.x - dy*size;
            points[2*i + 1].y = nextPoint.y + dx*size;
            points[2*i].x = nextPoint.x + dy*size;
            points[2*i].y = nextPoint.y - dx*size;

            currentPoint = nextPoint;
        }

        DrawTriangleStrip(points, color);
    }

    /**
     * Draw spline segment: Quadratic Bezier, 2 points, 1 control point
     * @param p1
     * @param c2
     * @param p3
     * @param thick
     * @param color
     */
    public void DrawSplineSegmentBezierQuadratic(Vector2 p1, Vector2 c2, Vector2 p3, float thick, Color color) {
        float step = 1.0f/SPLINE_SEGMENT_DIVISIONS;

        Vector2 previous = p1;
        Vector2 current = new Vector2();
        float t = 0.0f;

        Vector2[] points = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];

        for (int i = 1; i <= SPLINE_SEGMENT_DIVISIONS; i++) {
            t = step*(float)i;

            float a = (float) Math.pow(1.0f - t, 2);
            float b = 2.0f*(1.0f - t)*t;
            float c = (float) Math.pow(t, 2);

            // NOTE: The easing functions aren't suitable here because they don't take a control point
            current.y = a*p1.y + b*c2.y + c*p3.y;
            current.x = a*p1.x + b*c2.x + c*p3.x;

            float dy = current.y - previous.y;
            float dx = current.x - previous.x;
            float size = (float) (0.5f*thick/Math.sqrt(dx*dx+dy*dy));

            if (i == 1) {
                points[0].x = previous.x + dy*size;
                points[0].y = previous.y - dx*size;
                points[1].x = previous.x - dy*size;
                points[1].y = previous.y + dx*size;
            }

            points[2*i + 1].x = current.x - dy*size;
            points[2*i + 1].y = current.y + dx*size;
            points[2*i].x = current.x + dy*size;
            points[2*i].y = current.y - dx*size;

            previous = current;
        }

        DrawTriangleStrip(points, color);
    }

    /**
     * Draw spline segment: Cubic Bezier, 2 points, 2 control points
     * @param p1
     * @param c2
     * @param c3
     * @param p4
     * @param thick
     * @param color
     */
    public void DrawSplineSegmentBezierCubic(Vector2 p1, Vector2 c2, Vector2 c3, Vector2 p4, float thick, Color color) {
        float step = 1.0f/SPLINE_SEGMENT_DIVISIONS;

        Vector2 previous = p1;
        Vector2 current = new Vector2();
        float t = 0.0f;

        Vector2[] points = new Vector2[2*SPLINE_SEGMENT_DIVISIONS + 2];
        for (int i = 0; i < points.length; i++) {
            points[i] = new Vector2();
        }

        for (int i = 1; i <= SPLINE_SEGMENT_DIVISIONS; i++) {
            t = step*(float)i;

            float a = (float) Math.pow(1.0f - t, 3);
            float b = (float) (3.0f*Math.pow(1.0f - t, 2)*t);
            float c = (float) (3.0f*(1.0f - t)*Math.pow(t, 2));
            float d = (float) Math.pow(t, 3);

            current.y = a*p1.y + b*c2.y + c*c3.y + d*p4.y;
            current.x = a*p1.x + b*c2.x + c*c3.x + d*p4.x;

            float dy = current.y - previous.y;
            float dx = current.x - previous.x;
            float size = (float) (0.5f*thick/Math.sqrt(dx*dx+dy*dy));

            if (i == 1) {
                points[0].x = previous.x + dy*size;
                points[0].y = previous.y - dx*size;
                points[1].x = previous.x - dy*size;
                points[1].y = previous.y + dx*size;
            }

            points[2*i + 1].x = current.x - dy*size;
            points[2*i + 1].y = current.y + dx*size;
            points[2*i].x = current.x + dy*size;
            points[2*i].y = current.y - dx*size;

            previous = current;
        }

        DrawTriangleStrip(points, color);
    }

    /**
     * Get spline point for a given t [0.0f .. 1.0f], Linear
     * @param startPos
     * @param endPos
     * @param t
     * @return
     */
    public Vector2 GetSplinePointLinear(Vector2 startPos, Vector2 endPos, float t) {
        Vector2 point = new Vector2();

        point.x = startPos.x*(1.0f - t) + endPos.x*t;
        point.y = startPos.y*(1.0f - t) + endPos.y*t;

        return point;
    }

    /**
     * Get spline point for a given t [0.0f .. 1.0f], B-Spline
     * @param p1
     * @param p2
     * @param p3
     * @param p4
     * @param t
     * @return
     */
    public Vector2 GetSplinePointBasis(Vector2 p1, Vector2 p2, Vector2 p3, Vector2 p4, float t) {
        Vector2 point = new Vector2();

        float[] a = new float[4];
        float[] b = new float[4];

        a[0] = (-p1.x + 3*p2.x - 3*p3.x + p4.x)/6.0f;
        a[1] = (3*p1.x - 6*p2.x + 3*p3.x)/6.0f;
        a[2] = (-3*p1.x + 3*p3.x)/6.0f;
        a[3] = (p1.x + 4*p2.x + p3.x)/6.0f;

        b[0] = (-p1.y + 3*p2.y - 3*p3.y + p4.y)/6.0f;
        b[1] = (3*p1.y - 6*p2.y + 3*p3.y)/6.0f;
        b[2] = (-3*p1.y + 3*p3.y)/6.0f;
        b[3] = (p1.y + 4*p2.y + p3.y)/6.0f;

        point.x = a[3] + t*(a[2] + t*(a[1] + t*a[0]));
        point.y = b[3] + t*(b[2] + t*(b[1] + t*b[0]));

        return point;
    }

    /**
     * Get spline point for a given t [0.0f .. 1.0f], Catmull-Rom
     * @param p1
     * @param p2
     * @param p3
     * @param p4
     * @param t
     * @return
     */
    public Vector2 GetSplinePointCatmullRom(Vector2 p1, Vector2 p2, Vector2 p3, Vector2 p4, float t) {
        Vector2 point = new Vector2();

        float q0 = (-1*t*t*t) + (2*t*t) + (-1*t);
        float q1 = (3*t*t*t) + (-5*t*t) + 2;
        float q2 = (-3*t*t*t) + (4*t*t) + t;
        float q3 = t*t*t - t*t;

        point.x = 0.5f*((p1.x*q0) + (p2.x*q1) + (p3.x*q2) + (p4.x*q3));
        point.y = 0.5f*((p1.y*q0) + (p2.y*q1) + (p3.y*q2) + (p4.y*q3));

        return point;
    }

    /**
     * Get spline point for a given t [0.0f .. 1.0f], Quadratic Bezier
     * @param startPos
     * @param controlPos
     * @param endPos
     * @param t
     * @return
     */
    Vector2 GetSplinePointBezierQuadratic(Vector2 startPos, Vector2 controlPos, Vector2 endPos, float t) {
        Vector2 point = new Vector2();

        float a = (float) Math.pow(1.0f - t, 2);
        float b = 2.0f*(1.0f - t)*t;
        float c = (float) Math.pow(t, 2);

        point.y = a*startPos.y + b*controlPos.y + c*endPos.y;
        point.x = a*startPos.x + b*controlPos.x + c*endPos.x;

        return point;
    }

    /**
     * Get spline point for a given t [0.0f .. 1.0f], Cubic Bezier
     * @param startPos
     * @param startControlPos
     * @param endControlPos
     * @param endPos
     * @param t
     * @return
     */
    Vector2 GetSplinePointBezierCubic(Vector2 startPos, Vector2 startControlPos, Vector2 endControlPos, Vector2 endPos, float t)
    {
        Vector2 point = new Vector2();

        float a = (float) Math.pow(1.0f - t, 3);
        float b = (float) (3.0f*Math.pow(1.0f - t, 2)*t);
        float c = (float) (3.0f*(1.0f - t)*Math.pow(t, 2));
        float d = (float) Math.pow(t, 3);

        point.y = a*startPos.y + b*startControlPos.y + c*endControlPos.y + d*endPos.y;
        point.x = a*startPos.x + b*startControlPos.x + c*endControlPos.x + d*endPos.x;

        return point;
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition - Collision Detection functions
    //----------------------------------------------------------------------------------

    /**
     * Check collision between two rectangles
     *
     * @param rec1 Rectangle to check
     * @param rec2 Rectangle to check
     * @return Are rectangles colliding
     */
    public boolean CheckCollisionRecs(Rectangle rec1, Rectangle rec2) {
        boolean collision = (rec1.x < (rec2.x + rec2.width) && (rec1.x + rec1.width) > rec2.x) &&
                (rec1.y < (rec2.y + rec2.height) && (rec1.y + rec1.height) > rec2.y);

        return collision;
    }

    /**
     * Check collision between two circles
     *
     * @param center1 X, Y Position of circle 1 center
     * @param radius1 Length of radius for circle 1
     * @param center2 x, Y Position of circle 2 center
     * @param radius2 Length of radius for circle 2
     * @return Are circles colliding
     */
    public boolean CheckCollisionCircles(Vector2 center1, float radius1, Vector2 center2, float radius2) {
        boolean collision = false;

        float dx = center2.x - center1.x;      // X distance between centers
        float dy = center2.y - center1.y;      // Y distance between centers

        float distanceSquared = dx*dx + dy*dy; // Distance between centers squared
        float radiusSum = radius1 + radius2;

        collision = (distanceSquared <= (radiusSum*radiusSum));

        return collision;
    }

    /**
     * Check collision between circle and rectangle
     * NOTE: Reviewed version to take into account corner limit case
     *
     * @param center X, Y coordinate of circle center
     * @param radius Length of circle radius
     * @param rec    Rectangle to check
     * @return Are circle and rectangle colliding
     */
    public boolean CheckCollisionCircleRec(Vector2 center, float radius, Rectangle rec) {
        boolean collision = false;

        float recCenterX = rec.x + rec.width/2.0f;
        float recCenterY = rec.y + rec.height/2.0f;

        float dx = Math.abs(center.x - recCenterX);
        float dy = Math.abs(center.y - recCenterY);

        if ((dx <= (rec.width/2.0f + radius)) && (dy <= (rec.height/2.0f + radius))) {
            if (dx <= (rec.width/2.0f)) {
                collision = true;
            }
            else if (dy <= (rec.height/2.0f)) {
                collision = true;
            }
            else {
                float cornerDistanceSq = (dx - rec.width/2.0f)*(dx - rec.width/2.0f) + (dy - rec.height/2.0f)*(dy - rec.height/2.0f);

                collision = (cornerDistanceSq <= (radius*radius));
            }
        }

        return collision;
    }

    /**
     * Check if circle collides with a line created between two points [p1] and [p2]
     *
     * @param center (x, y) coordinate of the circle center
     * @param radius circle radius
     * @param p1 starting point of the line segment
     * @param p2 ending point of the line segment
     * @return {@code true} if line intersects circle
     */
    public boolean CheckCollisionCircleLine(Vector2 center, float radius, Vector2 p1, Vector2 p2) {
        boolean collision = false;

        float dx = p1.x - p2.x;
        float dy = p1.y - p2.y;

        if ((Math.abs(dx) + Math.abs(dy)) <= EPSILON) {
            collision = CheckCollisionCircles(p1, 0, center, radius);
        }
        else {
            float lengthSQ = ((dx*dx) + (dy*dy));
            float dotProduct = (((center.x - p1.x)*(p2.x - p1.x)) + ((center.y - p1.y)*(p2.y - p1.y)))/(lengthSQ);

            if (dotProduct > 1.0f) {
                dotProduct = 1.0f;
            }
            else if (dotProduct < 0.0f) {
                dotProduct = 0.0f;
            }

            float dx2 = (p1.x - (dotProduct*(dx))) - center.x;
            float dy2 = (p1.y - (dotProduct*(dy))) - center.y;
            float distanceSQ = ((dx2*dx2) + (dy2*dy2));

            if (distanceSQ <= radius*radius) {
                collision = true;
            }
        }

        return collision;
    }

    /**
     * Check if point is inside rectangle
     *
     * @param point X, Y coordinate
     * @param rec   area to check
     * @return Is point inside rectangle
     */
    public boolean CheckCollisionPointRec(Vector2 point, Rectangle rec) {
        boolean collision = (point.x >= rec.x) && (point.x < (rec.x + rec.width)) && (point.y >= rec.y) && (point.y < (rec.y + rec.height));


        return collision;
    }

    /**
     * Check if point is inside circle
     *
     * @param point  X, Y coordinate
     * @param center X, Y coordinate of circle center
     * @param radius length of the radius
     * @return Is point inside circle
     */
    public boolean CheckCollisionPointCircle(Vector2 point, Vector2 center, float radius) {
        boolean collision = false;

        float distanceSquared = (point.x - center.x)*(point.x - center.x) + (point.y - center.y)*(point.y - center.y);

        if (distanceSquared <= radius*radius) {
            collision = true;
        }

        return collision;
    }

    /**
     * Check if point is inside a triangle defined by three points (p1, p2, p3)
     *
     * @param point X, Y coordinate to check location
     * @param p1    X, Y coordinate of triangle
     * @param p2    X, Y coordinate of triangle
     * @param p3    X, Y coordinate of triangle
     * @return Is point inside of triangle
     */
    public boolean CheckCollisionPointTriangle(Vector2 point, Vector2 p1, Vector2 p2, Vector2 p3) {
        boolean collision = false;

        float alpha = ((p2.y - p3.y)*(point.x - p3.x) + (p3.x - p2.x)*(point.y - p3.y)) /
                ((p2.y - p3.y)*(p1.x - p3.x) + (p3.x - p2.x)*(p1.y - p3.y));

        float beta = ((p3.y - p1.y)*(point.x - p3.x) + (p1.x - p3.x)*(point.y - p3.y)) /
                ((p2.y - p3.y)*(p1.x - p3.x) + (p3.x - p2.x)*(p1.y - p3.y));

        float gamma = 1.0f - alpha - beta;

        if ((alpha > 0) && (beta > 0) && (gamma > 0)) collision = true;

        return collision;
    }

    /**
     * Check if point is within a polygon described by an array of vertices
     * @param point XY point to check
     * @param points Array of XY points to describe the polygon
     * @return If point is within polygon
     */
    public boolean CheckCollisionPointPolly(Vector2 point, Vector2[] points) {
        boolean collision = false;

        if (points.length > 2) {
            for (int i = 0, j = points.length - 1; i < points.length; j = i++) {
                if (
                        (points[i].y > point.y) != (points[j].y > point.y) &&
                        (point.x < (points[j].x - points[i].x)*(point.y - points[i].y)/(points[j].y - points[i].y) + points[i].x)
                ) {
                    collision = !collision;
                }
            }
        }

        return collision;
    }

    /**
     * Check the collision between two lines defined by two points each
     *
     * @param startPos1 X, Y coordinate for initial endpoint of line 1
     * @param endPos1   X, Y coordinate for final endpoint of line 1
     * @param startPos2 X, Y coordinate for initial endpoint of line 2
     * @param endPos2   X, Y coordinate for final endpoint of line 2
     * @param collisionPoint X, Y coordinate for location of collision
     * @return true if lines collide
     * @see <a href="https://en.wikipedia.org/wiki/Line-line_intersection#Given_two_points_on_each_line_segment">Line intersections</a>
     */
    @Contract(mutates = "param5")
    public boolean CheckCollisionLines(Vector2 startPos1, Vector2 endPos1, Vector2 startPos2, Vector2 endPos2, Vector2 collisionPoint) {
        boolean collision = false;

        float rx = endPos1.x - startPos1.x;
        float ry = endPos1.y - startPos1.y;
        float sx = endPos2.x - startPos2.x;
        float sy = endPos2.y - startPos2.y;

        float div = rx*sy - ry*sx;

        if (Math.abs(div) >= EPSILON) {
            float s12x = startPos2.x - startPos1.x;
            float s12y = startPos2.y - startPos1.y;

            float t = (s12x*sy - s12y*sx)/div;
            float u = (s12x*ry - s12y*rx)/div;

            if ((0.0f <= t) && (t <= 1.0f) && (0.0f <= u) && (u <= 1.0f)) {
                if (collisionPoint != null) {
                    collisionPoint.x = startPos1.x + t*rx;
                    collisionPoint.y = startPos1.y + t*ry;
                }

                collision = true;
            }
        }

        return collision;
    }

    /**
     * Check if point belongs to line created between two points [p1] and [p2] with defined margin in pixels [threshold]
     * @param point Point to check
     * @param p1 X, Y coordinate for the initial endpoint of line 1
     * @param p2 X, Y coordinate for the final endpoint of line 1
     * @param threshold margin in pixels
     * @return {@code true} if the point belongs to the line, {@code false} otherwise
     */
    boolean CheckCollisionPointLine(Vector2 point, Vector2 p1, Vector2 p2, int threshold) {
        boolean collision = false;
        float dxc = point.x - p1.x;
        float dyc = point.y - p1.y;
        float dxl = p2.x - p1.x;
        float dyl = p2.y - p1.y;
        float cross = dxc*dyl - dyc*dxl;

        if (Math.abs(cross) < (threshold*Math.max(Math.abs(dxl), Math.abs(dyl)))) {
            if (Math.abs(dxl) >= Math.abs(dyl))
                collision = (dxl > 0)? ((p1.x <= point.x) && (point.x <= p2.x)) : ((p2.x <= point.x) && (point.x <= p1.x));
            else
                collision = (dyl > 0)? ((p1.y <= point.y) && (point.y <= p2.y)) : ((p2.y <= point.y) && (point.y <= p1.y));
        }

        return collision;
    }

    /**
     * Get collision rectangle for two rectangles collision
     * @param rec1 Rectangle 1
     * @param rec2 Rectangle 2
     * @return Collision rectangle
     */
    public Rectangle GetCollisionRec(Rectangle rec1, Rectangle rec2) {
        Rectangle overlap = new Rectangle();

        float left = Math.max(rec1.x, rec2.x);
        float right1 = rec1.x + rec1.width;
        float right2 = rec2.x + rec2.width;
        float right = Math.min(right1, right2);
        float top = Math.max(rec1.y, rec2.y);
        float bottom1 = rec1.y + rec1.height;
        float bottom2 = rec2.y + rec2.height;
        float bottom = Math.min(bottom1, bottom2);

        if ((left < right) && (top < bottom)) {
            overlap.x = left;
            overlap.y = top;
            overlap.width = right - left;
            overlap.height = bottom - top;
        }

        return overlap;
    }

    //----------------------------------------------------------------------------------
    // Module Internal Functions Definition
    //----------------------------------------------------------------------------------

    // Cubic easing in-out
    // NOTE: Used by DrawLineBezier() only
    private float EaseCubicInOut(float t, float b, float c, float d) {
        float result = 0.0f;
        t /= 0.5f*d;
        if (t < 1) {
            result = 0.5f*c*t*t*t + b;
        }
        else {
            t -= 2;
            result = 0.5f*c*(t*t*t + 2.0f) + b;
        }

        return result;
    }
}