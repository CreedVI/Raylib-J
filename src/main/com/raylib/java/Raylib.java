package com.raylib.java;

import com.raylib.java.core.rCore;
import com.raylib.java.core.tracelog.TraceLog;
import com.raylib.java.gestures.rGestures;
import com.raylib.java.io.FileIO;
import com.raylib.java.models.rModels;
import com.raylib.java.raudio.rAudio;
import com.raylib.java.rlgl.RLGL;
import com.raylib.java.shapes.rShapes;
import com.raylib.java.text.rText;
import com.raylib.java.textures.rTextures;
import org.jetbrains.annotations.Contract;

/**
 * raylib v6.0 - A simple and easy-to-use library to enjoy videogames programming (www.raylib.com)
 *
 *   FEATURES:
 *   <ul>
 *       <li>NO external dependencies, all required libraries included with raylib</li>
 *       <li>Multiplatform: Windows, Linux, macOS, FreeBSD, Web, Android, Raspberry Pi, DRM native...</li>
 *       <li>Written in plain C code (C99) in PascalCase/camelCase notation</li>
 *       <li>Hardware accelerated with OpenGL (1.1, 2.1, 3.3, 4.3, ES2, ES3 - choose at compile)</li>
 *       <li>Software renderer optional, for systems with no GPU: [rlsw]</li>
 *       <li>Custom OpenGL abstraction layer (usable as standalone module): [rlgl]</li>
 *       <li>Multiple Fonts formats supported (TTF, OTF, FNT, BDF, Sprite fonts)</li>
 *       <li>Many texture formats supported, including compressed formats (DXT, ETC, ASTC)</li>
 *       <li>Full 3d support for 3d Shapes, Models, Billboards, Heightmaps and more!</li>
 *       <li>Flexible Materials system, supporting classic maps and PBR maps</li>
 *       <li>Animated 3D models supported (skeletal bones animation) (IQM, M3D, GLTF)</li>
 *       <li>Shaders support, including Model shaders and Postprocessing shaders</li>
 *       <li>Powerful math module for Vector, Matrix and Quaternion operations: [raymath]</li>
 *       <li>Audio loading and playing with streaming support (WAV, OGG, MP3, FLAC, QOA, XM, MOD)</li>
 *       <li>VR stereo rendering with configurable HMD device parameters</li>
 *       <li>Bindings to multiple programming languages available!</li>
 *   </ul>
 *
 *   NOTES:
 *   <ul>
 *       <li>One default Font is loaded on InitWindow()->LoadFontDefault() [core, text]</li>
 *       <li>One default Texture2D is loaded on rlglInit(), 1x1 white pixel R8G8B8A8 [rlgl] (OpenGL 3.3 or ES2)</li>
 *       <li>One default Shader is loaded on rlglInit()->rlLoadShaderDefault() [rlgl] (OpenGL 3.3 or ES2)</li>
 *       <li>One default RenderBatch is loaded on rlglInit()->rlLoadRenderBatch() [rlgl] (OpenGL 3.3 or ES2)</li>
 *    </ul>
 *
 *   DEPENDENCIES:
 *   <ul>
 *       <li>[rcore] Depends on the selected platform backend, check rcore.c header for details</li>
 *       <li>[rlgl] glad/glad_gles2 (David Herberth - github.com/Dav1dde/glad) for OpenGL extensions loading</li>
 *       <li>[raudio] miniaudio (David Reid - github.com/mackron/miniaudio) for audio device/context management</li>
 *    </ul>
 *
 *   OPTIONAL DEPENDENCIES (included):
 *   <ul>
 *       <li>[rcore] sinfl (Micha Mettke) for DEFLATE decompression algorithm</li>
 *       <li>[rcore] sdefl (Micha Mettke) for DEFLATE compression algorithm</li>
 *       <li>[rcore] rprand (Ramon Santamaria) for pseudo-random numbers generation</li>
 *       <li>[rtextures] qoi (Dominic Szablewski - https://phoboslab.org) for QOI image management</li>
 *       <li>[rtextures] stb_image (Sean Barrett) for images loading (BMP, TGA, PNG, JPEG, HDR...)</li>
 *       <li>[rtextures] stb_image_write (Sean Barrett) for image writing (BMP, TGA, PNG, JPG)</li>
 *       <li>[rtextures] stb_image_resize2 (Sean Barrett) for image resizing algorithms</li>
 *       <li>[rtextures] stb_perlin (Sean Barrett) for Perlin Noise image generation</li>
 *       <li>[rtextures] rltexgpu (Ramon Santamaria) for GPU-compressed texture formats</li>
 *       <li>[rtext] stb_truetype (Sean Barrett) for ttf fonts loading</li>
 *       <li>[rtext] stb_rect_pack (Sean Barrett) for rectangles packing</li>
 *       <li>[rmodels] par_shapes (Philip Rideout) for parametric 3d shapes generation</li>
 *       <li>[rmodels] tinyobj_loader_c (Syoyo Fujita) for models loading (OBJ, MTL)</li>
 *       <li>[rmodels] cgltf (Johannes Kuhlmann) for models loading (glTF)</li>
 *       <li>[rmodels] m3d (bzt) for models loading (M3D, https://bztsrc.gitlab.io/model3d)</li>
 *       <li>[rmodels] vox_loader (Johann Nadalutti) for models loading (VOX)</li>
 *       <li>[raudio] dr_wav (David Reid) for WAV audio file loading</li>
 *       <li>[raudio] dr_flac (David Reid) for FLAC audio file loading</li>
 *       <li>[raudio] dr_mp3 (David Reid) for MP3 audio file loading</li>
 *       <li>[raudio] stb_vorbis (Sean Barrett) for OGG audio loading</li>
 *       <li>[raudio] jar_xm (Joshua Reisenauer) for XM audio module loading</li>
 *       <li>[raudio] jar_mod (Joshua Reisenauer) for MOD audio module loading</li>
 *       <li>[raudio] qoa (Dominic Szablewski - https://phoboslab.org) for QOA audio management</li>
 *    </ul>
 *
 *   <hr/>
 *
 *   LICENSE: zlib/libpng <br/>
 *   <br/>
 *   raylib is licensed under an unmodified zlib/libpng license, which is an OSI-certified, <br/>
 *   BSD-like license that allows static linking with closed source software: <br/>
 *   <br/>
 *   Copyright (c) 2013-2026 Ramon Santamaria (@raysan5) <br/>
 *   <br/>
 *   This software is provided "as-is", without any express or implied warranty. In no event <br/>
 *   will the authors be held liable for any damages arising from the use of this software. <br/>
 *   <br/>
 *   Permission is granted to anyone to use this software for any purpose, including commercial <br/>
 *   applications, and to alter it and redistribute it freely, subject to the following restrictions: <br/>
 *   <br/>
 *     1. The origin of this software must not be misrepresented; you must not claim that you <br/>
 *     wrote the original software. If you use this software in a product, an acknowledgment <br/>
 *     in the product documentation would be appreciated but is not required. <br/>
 *   <br/>
 *     2. Altered source versions must be plainly marked as such, and must not be misrepresented <br/>
 *     as being the original software. <br/>
 *   <br/>
 *     3. This notice may not be removed or altered from any source distribution. <br/>
 * */
public class Raylib {

    /**
     * RLGL module
     */
    public RLGL rlgl;
    /**
     * Raylib core module
     */
    public rCore core;
    /**
     * File IO module
     */
    public FileIO files;
    /**
     * Raylib config module
     */
    public Config config;
    /**
     * Raylib text module
     */
    public rText text;
    /**
     * Raylib shapes module
     */
    public rShapes shapes;
    /**
     * Raylib textures module
     */
    public rTextures textures;
    /**
     * Raylib models module
     */
    public rModels models;
    /**
     * Raylib gestures module
     */
    public rGestures gestures;
    /**
     * Raylib audio module
     */
    public rAudio audio;
    /**
     * Raylib trace log module
     */
    public TraceLog tracelog;

    /**
     * Create a new Raylib instance.
     */
    public Raylib() {
        Init();
    }

    /**
     * Create a new Raylib instance and initialize the window
     *
     * @param ScreenWidth  Width of the window in pixels
     * @param ScreenHeight Height of the window in pixels
     * @param title        Title to display for the window
     */
    public Raylib(int ScreenWidth, int ScreenHeight, String title) {
        Init();

        core.InitWindow(ScreenWidth, ScreenHeight, title);
    }

    /**
     * Initialise Raylib modules
     */
    @Contract(mutates = "this")
    private void Init() {
        this.config = new Config();
        this.rlgl = new RLGL(this);
        this.core = new rCore(this);
        this.files = new FileIO(this);
        this.textures = new rTextures(this);
        this.text = new rText(this);
        this.audio = new rAudio(this);
        this.shapes = new rShapes(this);
        this.models = new rModels(this);
        this.gestures = new rGestures(this);
    }

}
