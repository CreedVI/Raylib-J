package com.raylib.java.core;

import com.raylib.java.Raylib;
import com.raylib.java.core.callback.TraceLogCallback;
import com.raylib.java.core.input.Gamepad;
import com.raylib.java.core.input.Input;
import com.raylib.java.core.input.Mouse;
import com.raylib.java.core.platforms.Desktop;
import com.raylib.java.core.platforms.Platform;
import com.raylib.java.core.tracelog.TraceLog;
import com.raylib.java.gestures.GestureEvent;
import com.raylib.java.structs.*;
import com.raylib.java.core.rcamera.Camera2D;
import com.raylib.java.core.rcamera.Camera3D;
import org.jetbrains.annotations.Contract;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

import static com.raylib.java.Config.ConfigFlag.*;
import static com.raylib.java.Config.*;
import static com.raylib.java.core.input.Gamepad.GamepadAxis.GAMEPAD_AXIS_LEFT_TRIGGER;
import static com.raylib.java.core.input.Gamepad.GamepadAxis.GAMEPAD_AXIS_RIGHT_TRIGGER;
import static com.raylib.java.core.input.Keyboard.KEY_F12;
import static com.raylib.java.core.input.Keyboard.KEY_ESCAPE;
import static com.raylib.java.core.tracelog.TraceLog.TracelogType.*;
import static com.raylib.java.gestures.GestureEvent.Gesture.GESTURE_NONE;
import static com.raylib.java.rlgl.RLGL.*;
import static com.raylib.java.rlgl.RLGL.rlBlendMode.BLEND_ALPHA;
import static com.raylib.java.structs.AutomationEvent.AutomationEventType.*;
import static com.raylib.java.core.input.Mouse.MouseCursor.MOUSE_CURSOR_ARROW;
import static com.raylib.java.core.rcamera.Camera3D.CameraProjection.CAMERA_ORTHOGRAPHIC;
import static com.raylib.java.core.rcamera.Camera3D.CameraProjection.CAMERA_PERSPECTIVE;
import static com.raylib.java.raymath.Raymath.*;
import static com.raylib.java.rlgl.RLGL.rlPixelFormat.PIXELFORMAT_UNCOMPRESSED_R8G8B8A8;
import static com.raylib.java.rlgl.RLGL.rlShaderLocationIndex.*;
import static org.lwjgl.glfw.GLFW.*;

public class rCore {

    /**********************************************************************************************
     *
     *   rcore - Window/display management, Graphic device/context management and input management
     *
     *   PLATFORMS SUPPORTED:
     *       > PLATFORM_DESKTOP_GLFW (GLFW backend):
     *           - Windows (Win32, Win64)
     *           - Linux (X11/Wayland desktop mode)
     *           - macOS/OSX (x64, arm64)
     *           - FreeBSD, OpenBSD, NetBSD, DragonFly (X11 desktop)
     *       > PLATFORM_DESKTOP_SDL (SDL backend):
     *           - Windows (Win32, Win64)
     *           - Linux (X11/Wayland desktop mode)
     *           - Others (not tested)
     *       > PLATFORM_DESKTOP_RGFW (RGFW backend):
     *           - Windows (Win32, Win64)
     *           - Linux (X11/Wayland desktop mode)
     *           - macOS/OSX (x64, arm64)
     *           - Others (not tested)
     *       > PLATFORM_DESKTOP_WIN32 (native Win32):
     *           - Windows (Win32, Win64)
     *       > PLATFORM_WEB (GLFW + Emscripten):
     *           - HTML5 (WebAssembly)
     *       > PLATFORM_WEB_EMSCRIPTEN (Emscripten):
     *           - HTML5 (WebAssembly)
     *       > PLATFORM_WEB_RGFW (Emscripten):
     *           - HTML5 (WebAssembly)
     *       > PLATFORM_DRM (native DRM):
     *           - Raspberry Pi 0-5 (DRM/KMS)
     *           - Linux DRM subsystem (KMS mode)
     *           - Embedded devices (with GPU)
     *       > PLATFORM_ANDROID (native NDK):
     *           - Android (ARM, ARM64)
     *       > PLATFORM_MEMORY
     *           - Memory framebuffer output, using software renderer, no OS required
     *
     *   CONFIGURATION:
     *       #define SUPPORT_CAMERA_SYSTEM       1
     *           Camera module is included (rcamera.h) and multiple predefined cameras are available:
     *               free, 1st/3rd person, orbital, custom
     *
     *       #define SUPPORT_GESTURES_SYSTEM     1
     *           Gestures module is included (rgestures.h) to support gestures detection: tap, hold, swipe, drag
     *
     *       #define SUPPORT_MOUSE_GESTURES      1
     *           Mouse gestures are directly mapped like touches and processed by gestures system
     *
     *       #define SUPPORT_BUSY_WAIT_LOOP      1
     *           Use busy wait loop for timing sync, if not defined, a high-resolution timer is set up and used
     *
     *       #define SUPPORT_PARTIALBUSY_WAIT_LOOP 0
     *           Use a partial-busy wait loop, in this case frame sleeps for most of the time and runs a busy-wait-loop at the end
     *
     *       #define SUPPORT_SCREEN_CAPTURE      1
     *           Allow automatic screen capture of current screen pressing F12, defined in KeyCallback()
     *
     *       #define SUPPORT_COMPRESSION_API     1
     *           Support CompressData() and DecompressData() functions, those functions use zlib implementation
     *           provided by stb_image and stb_image_write libraries, so, those libraries must be enabled on textures module
     *           for linkage
     *
     *       #define SUPPORT_AUTOMATION_EVENTS   1
     *           Support automatic events recording and playing, useful for automated testing systems or AI based game playing
     *
     *   DEPENDENCIES:
     *       raymath  - 3D math functionality (Vector2, Vector3, Matrix, Quaternion)
     *       camera   - Multiple 3D camera modes (free, orbital, 1st person, 3rd person)
     *       gestures - Gestures system for touch-ready devices (or simulated from mouse inputs)
     *
     *
     *   LICENSE: zlib/libpng
     *
     *   Copyright (c) 2013-2026 Ramon Santamaria (@raysan5) and contributors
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
     **********************************************************************************************/

    public final Window window;
    public final Input input;
    public final Time time;

    AutomationEventList currentEventList;
    int eventCount = 0;                 // Events count
    public boolean automationEventPlaying = false;      // Play events
    public boolean automationEventRecording = false;    // Record events
    short automationEventEnabled = 0b0000001111111111;    // Events enabled for checking

    public int screenshotCounter = 0;

    //Globals required for FPS calculation
    private static int index = 0;
    private static final float[] history = new float[30]; //FPS_CAPTURE_FRAMES_COUNT
    private static float average = 0, last = 0;

    private final Random random;

    private final Raylib context;
    private Platform platform;

    public rCore(Raylib context) {
        this.context = context;

        SetTraceLogCallback(new TraceLogCallback());
        this.window = new Window();
        this.input = new Input();
        this.time = new Time();
        this.random = new Random();
        this.currentEventList = new AutomationEventList();
    }

    /**
     * Set a specific platform backend. Can be used to set custom backends implementing the {@code Platform} interface.
     *
     * @param platform Platform backend to use
     * @return {@code true} if platform backend is successfully set.
     */
    public boolean SetPlatform(Platform platform) {
        if (!window.isReady()) {
            this.platform = platform;
            return true;
        }
        else {
            context.tracelog.TRACELOG(LOG_WARNING, "Attempted to set platform backend after initialising window.");
            return false;
        }
    }

    /**
     * Retrieve current platform backend
     */
    public Platform GetPlatform() {
        return platform;
    }

    /**
     * Initialize window and OpenGL context. <br/>
     *
     * @param width  Window width in pixels
     * @param height Window height in pixels
     * @param title  Window title - passing null will use a default title
     */
    public void InitWindow(int width, int height, String title) {
        context.tracelog.TRACELOG(LOG_INFO, "Initializing raylib %s", RAYLIB_VERSION);

        if (PLATFORM_DESKTOP) {
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: DESKTOP (GLFW)");
            this.SetPlatform(new Desktop(context));
        }
        /*
        TODO: ..?
        else if(PLATFORM_DESKTOP_SDL) {
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: DESKTOP (SDL)");
        }
        else if(PLATFORM_WEB) {
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: WEB (HTML5)");
        }
        else if(PLATFORM_DRM) {
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: NATIVE DRM");
        }
        else if(PLATFORM_ANDROID) {
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: ANDROID");
        }
         */
        else {
            // TODO: Include your custom platform backend!
            // i.e software rendering backend or console backend!
            context.tracelog.TRACELOG(LOG_INFO, "Platform backend: CUSTOM");
        }

        context.tracelog.TRACELOG(LOG_INFO, "Supported raylib modules: ");
        context.tracelog.TRACELOG(LOG_INFO, "    > rcore:..... loaded (mandatory)");
        context.tracelog.TRACELOG(LOG_INFO, "    > rlgl:...... loaded (mandatory)");

        if (SUPPORT_MODULE_RSHAPES) {
            context.tracelog.TRACELOG(LOG_INFO, "    > rshapes:... loaded (optional)");
        }
        else {
            context.tracelog.TRACELOG(LOG_INFO, "    > rshapes:... not loaded (optional)");
        }

        if (SUPPORT_MODULE_RTEXTURES) {
            context.tracelog.TRACELOG(LOG_INFO, "    > rtextures:. loaded (optional)");
        }
        else {
            context.tracelog.TRACELOG(LOG_INFO, "    > rtextures:. not loaded (optional)");
        }

        if (SUPPORT_MODULE_RTEXT) {
            context.tracelog.TRACELOG(LOG_INFO, "    > rtext:..... loaded (optional)");
        }
        else {
            context.tracelog.TRACELOG(LOG_INFO, "    > rtext:..... not loaded (optional)");
        }

        if (SUPPORT_MODULE_RMODELS) {
            context.tracelog.TRACELOG(LOG_INFO, "    > rmodels:... loaded (optional)");
        }
        else {
            context.tracelog.TRACELOG(LOG_INFO, "    > rmodels:... not loaded (optional)");
        }

        if (SUPPORT_MODULE_RAUDIO) {
            context.tracelog.TRACELOG(LOG_INFO, "    > raudio:.... loaded (optional)");
        }
        else {
            context.tracelog.TRACELOG(LOG_INFO, "    > raudio:.... not loaded (optional)");
        }

        // Initialize window data
        window.screen.width = width;
        window.screen.height = height;
        window.eventWaiting = false;
        window.screenScale = MatrixIdentity();     // No draw scaling required by default
        if ((title != null) && (!title.isEmpty())) {
            window.title = title;
        }
        else {
            window.title = "Raylib-J Application";
        }

        // Initialize global input state
        input.keyboard.setExitKey(KEY_ESCAPE);
        input.mouse.setScale(new Vector2(1.0f, 1.0f));
        input.mouse.setCursor(MOUSE_CURSOR_ARROW);
        for (int i = 0; i < input.gamepad.length; i++) {
            input.gamepad[i].setLastButtonPressed(0);
        }

        if (SUPPORT_EVENTS_WAITING) {
            window.eventWaiting = true;
        }

        // Initialize platform
        //--------------------------------------------------------------
        int result = platform.InitPlatform();

        if (result != 0) {
            context.tracelog.TRACELOG(LOG_WARNING, "SYSTEM: Failed to initialize platform");
            return;
        }

        // Initialize render dimensions for embedded platforms
        // NOTE: On desktop platforms (GLFW, SDL, etc.), CORE.Window.render.width/height are set during window creation
        // On embedded platforms with no window manager, InitPlatform() doesn't set these values, so they should be initialized
        // here from screen dimensions (which are set from the InitWindow parameters)
        if ((window.render.width == 0) || (window.render.height == 0)) {
            window.render.width = window.screen.width;
            window.render.height = window.screen.height;
        }

        //--------------------------------------------------------------

        // Initialize rlgl default data (buffers and shaders)
        // NOTE: Current fbo size is stored as globals in rlgl for convenience
        context.rlgl.rlglInit(window.render.width, window.render.height);

        // Setup default viewport
        SetupViewport(window.render.width, window.render.height);

        if (SUPPORT_MODULE_RTEXT) {
            // Load default font
            // WARNING: External function: Module required: rtext
            context.text.LoadFontDefault();
            if (SUPPORT_MODULE_RSHAPES) {
                // Set font white rectangle for shapes drawing, so shapes and text can be batched together
                // WARNING: rshapes module is required, if not available, default internal white rectangle is used
                Rectangle rec = context.text.GetFontDefault().recs[95];
                if ((window.flags & FLAG_MSAA_4X_HINT) != 0) {
                    // NOTE: Try to maximize rec padding to avoid pixel bleeding on MSAA filtering
                    context.shapes.SetShapesTexture(context.text.GetFontDefault().texture, new Rectangle(rec.x + 2, rec.y + 2, 1, 1));
                }
                else {
                    // NOTE: Set up a 1px padding on char rectangle to avoid pixel bleeding
                    context.shapes.SetShapesTexture(context.text.GetFontDefault().texture, new Rectangle(rec.x + 1, rec.y + 1, rec.width - 2, rec.height - 2));
                }
            }
        }
        else {
            if (SUPPORT_MODULE_RSHAPES) {
                // Set default texture and rectangle to be used for shapes drawing
                // NOTE: rlgl default texture is a 1x1 pixel UNCOMPRESSED_R8G8B8A8
                Texture2D texture = new Texture2D(context.rlgl.rlGetTextureIdDefault(), 1, 1, 1, PIXELFORMAT_UNCOMPRESSED_R8G8B8A8);
                context.shapes.SetShapesTexture(texture, new Rectangle(0.0f, 0.0f, 1.0f, 1.0f));    // WARNING: Module required: rshapes
            }
        }

        time.frameCounter = 0;
        window.shouldClose = false;

        // Initialize random seed
        SetRandomSeed((long) time.frame);

        context.tracelog.TRACELOG(LOG_INFO, "SYSTEM: Working Directory: %s", context.files.GetWorkingDirectory());
    }

    /**
     * Close window and unload OpenGL context
     */
    public void CloseWindow() {
        if (SUPPORT_MODULE_RTEXT) {
            context.text.UnloadFontDefault();        // WARNING: Module required: rtext
        }
        context.rlgl.rlglClose();                // De-init rlgl

        // De-initialize platform
        //--------------------------------------------------------------
        platform.ClosePlatform();
        //--------------------------------------------------------------

        window.ready = false;
        context.tracelog.TRACELOG(LOG_INFO, "Window closed successfully");
    }

    /**
     * Check if KEY_ESCAPE pressed or close icon pressed
     *
     * @return {@code true} if the window is ready to close.
     * NOTE: Must be inverted for use in a while loop
     */
    public boolean WindowShouldClose() {
        return platform.WindowShouldClose();
    }

    /**
     * Check if the window has been initialized successfully
     *
     * @return {@code true} if the window was initialized successfully
     */
    public boolean IsWindowReady() {
        return window.ready;
    }

    /**
     * Check if the window is currently fullscreen
     *
     * @return {@code true} if the window is fullscreen
     */
    public boolean IsWindowFullscreen() {
        return ((window.flags & FLAG_FULLSCREEN_MODE) > 0);
    }

    /**
     * Check if the window is currently hidden
     *
     * @return {@code true} if the window is hidden
     */
    public boolean IsWindowHidden() {
        return ((window.flags & FLAG_WINDOW_HIDDEN) > 0);
    }

    /**
     * Check if the window has been minimized
     */
    public boolean IsWindowMinimized() {
        return ((window.flags & FLAG_WINDOW_MINIMIZED) > 0);
    }

    /**
     * Check if the window has been maximized (only PLATFORM_DESKTOP)
     *
     * @return {@code true} if the window is maximized.
     */
    public boolean IsWindowMaximized() {
        return ((window.flags & FLAG_WINDOW_MAXIMIZED) > 0);
    }

    /**
     * Check if the window has the focus
     *
     * @return {@code true} if the window is focused.
     */
    public boolean IsWindowFocused() {
        return ((window.flags & FLAG_WINDOW_UNFOCUSED) == 0);
    }

    /**
     * Check if the window has been resized since the last frame.
     *
     * @return {@code true} if the window was resized since the last frame.
     */
    public boolean IsWindowResized() {
        return window.resizedLastFrame;
    }

    /**
     * Check if one specific window flag is enabled
     *
     * @param flag Window flag to be checked
     * @return {@code true} if flag is enabled
     */
    public boolean IsWindowState(int flag) {
        return ((window.flags & flag) > 0);
    }

    /**
     * Toggle fullscreen mode (only PLATFORM_DESKTOP)
     */
    public void ToggleFullscreen() {
        platform.ToggleFullscreen();
    }

    /**
     * Toggle borderless windowed mode (only PLATFORM_DESKTOP)
     */
    public void ToggleBorderlessWindowed() {
        platform.ToggleBorderlessWindowed();
    }

    /**
     * Set window state: maximized, if resizable (only PLATFORM_DESKTOP)
     */
    public void MaximizeWindow() {
        platform.MaximizeWindow();
    }

    /**
     * Set window state: minimized (only PLATFORM_DESKTOP)
     */
    public void MinimizeWindow() {
        platform.MinimizeWindow();
    }

    /**
     * Set window state: not minimized/maximized (only PLATFORM_DESKTOP)
     */
    public void RestoreWindow() {
        platform.RestoreWindow();
    }

    /**
     * Set the window's configuration state using flags.
     *
     * @param flags {@code int} whose binary value represents the flags to set.
     */
    public void SetWindowState(int flags) {
        platform.SetWindowState(flags);
    }

    /**
     * Clear window configuration state flags
     *
     * @param flags {@code int} whose binary value represents the flags to clear.
     */
    public void ClearWindowState(int flags) {
        platform.ClearWindowState(flags);
    }

    /**
     * Set icon for window (only PLATFORM_DESKTOP)
     *
     * @param image RGBA, 8 bits per channel formatted image
     */
    public void SetWindowIcon(Image image) {
        platform.SetWindowIcon(image);
    }

    /**
     * Set icons for window (multiple images, only PLATFORM_DESKTOP)<br/>
     * The images are used depending on provided sizes<br/>
     * Standard Windows icon sizes: 256, 128, 96, 64, 48, 32, 24, 16
     *
     * @param images {@code List} of RGBA, 8 bits per channel formatted images to set as window icons.
     */
    public void SetWindowIcons(List<Image> images) {
        platform.SetWindowIcons(images);
    }

    /**
     * Set title for window (only PLATFORM_DESKTOP)
     *
     * @param title String to be displayed on window title bar
     */
    public void SetWindowTitle(String title) {
        platform.SetWindowTitle(title);
    }

    /**
     * Set window position on screen (windowed mode)
     *
     * @param x position on the x-axis of the screen for the top-left corner of the window
     * @param y position on the y-axis of the screen for the top-left corner of the window
     */
    public void SetWindowPosition(int x, int y) {
        platform.SetWindowPosition(x, y);
    }

    /**
     * Set window position on screen (windowed mode)
     *
     * @param position x,y coordinate pair for the top-left corner of the window
     */
    public void SetWindowPosition(Vector2 position) {
        platform.SetWindowPosition((int) position.x, (int) position.y);
    }

    /**
     * Set monitor for the current window (fullscreen mode)
     *
     * @param monitor GLFW monitor handle to display on.
     */
    public void SetWindowMonitor(int monitor) {
        platform.SetWindowMonitor(monitor);
    }

    /**
     * Set window minimum dimensions (FLAG_WINDOW_RESIZABLE)
     *
     * @param width  minimum width (in pixels) the window must be
     * @param height minimum height (in pixels) the window must be
     */
    public void SetWindowMinSize(int width, int height) {
        platform.SetWindowMinSize(width, height);
    }

    /**
     * Set window maximum dimensions (FLAG_WINDOW_RESIZABLE)
     *
     * @param width  maximum width (in pixels) the window must be
     * @param height maximum height (in pixels) the window must be
     */
    public void SetWindowMaxSize(int width, int height) {
        platform.SetWindowMaxSize(width, height);
    }

    /**
     * Set window dimensions
     *
     * @param width  width (in pixels) the window should be
     * @param height height (in pixels) the window should be
     */
    public void SetWindowSize(int width, int height) {
        platform.SetWindowSize(width, height);
    }

    /**
     * Set window opacity
     *
     * @param opacity Normalised (between 0.0 and 1.0) value.<br/>
     *                1.0f is fully opaque <br/>
     *                0.0f is fully transparent
     */
    public void SetWindowOpacity(float opacity) {
        platform.SetWindowOpacity(opacity);
    }

    /**
     * Set window focused (only PLATFORM_DESKTOP)
     */
    public void SetWindowFocused() {
        platform.SetWindowFocused();
    }

    /**
     * Get current screen width
     *
     * @return Width of current window
     */
    public int GetScreenWidth() {
        return window.screen.width;
    }

    /**
     * Get current screen height
     *
     * @return Height of current window
     */
    public int GetScreenHeight() {
        return window.screen.height;
    }

    /**
     * Get current render width
     *
     * @return Current render width taking HiDPI into account
     */
    public int GetRenderWidth() {
        int width = 0;

        if (window.usingFbo) {
            width = window.currentFbo.width;
        }
        else {
            width = window.render.width;
        }

        return width;
    }

    /**
     * Get current render height
     *
     * @return Current render height taking HiDPI into account
     */
    public int GetRenderHeight() {
        int height = 0;

        if (window.usingFbo) {
            height = window.currentFbo.height;
        }
        else {
            height = window.render.height;
        }

        return height;
    }

    /**
     * Get native window handle
     *
     * @return native (GLFW) window handle
     */
    public long GetWindowHandle() {
        return platform.GetWindowHandle();
    }

    /**
     * Get number of monitors
     *
     * @return number of monitors detected
     */
    public int GetMonitorCount() {
        return platform.GetMonitorCount();
    }

    /**
     * Get monitor the window is presently on
     *
     * @return monitor the window is rendered on
     */
    public int GetCurrentMonitor() {
        return platform.GetCurrentMonitor();
    }

    /**
     * Get selected monitor position
     *
     * @param monitor desired monitor number
     * @return x,y pair that defines monitor's upper left corner in pixel-space
     */
    public Vector2 GetMonitorPosition(int monitor) {
        return platform.GetMonitorPosition(monitor);
    }

    /**
     * Get selected monitor width (currently used by monitor)
     *
     * @param monitor desired monitor number
     * @return monitor width
     */
    public int GetMonitorWidth(int monitor) {
        return platform.GetMonitorWidth(monitor);
    }

    /**
     * Get selected monitor height (currently used by monitor)
     *
     * @param monitor desired monitor number
     * @return monitor height
     */
    public int GetMonitorHeight(int monitor) {
        return platform.GetMonitorHeight(monitor);
    }

    /**
     * Get selected monitor physical width in millimetres
     *
     * @param monitor Monitor to evaluate
     * @return Width in millimeters
     */
    public int GetMonitorPhysicalWidth(int monitor) {
        return platform.GetMonitorPhysicalWidth(monitor);
    }

    /**
     * Get selected monitor physical height in millimetres
     *
     * @param monitor Monitor to evaluate
     * @return Height in millimeters
     */
    public int GetMonitorPhysicalHeight(int monitor) {
        return platform.GetMonitorPhysicalHeight(monitor);
    }

    /**
     * Get selected monitor refresh rate
     *
     * @param monitor Monitor to evaluate
     * @return Refresh rate (in hertz)
     */
    public int GetMonitorRefreshRate(int monitor) {
        return platform.GetMonitorRefreshRate(monitor);
    }

    /**
     * Get window position
     *
     * @return x,y coordinate of window's top left corner
     */
    public Vector2 GetWindowPosition() {
        return platform.GetWindowPosition();
    }

    /**
     * Get window scale DPI factor
     *
     * @return DPI scale factor
     */
    public Vector2 GetWindowScaleDPI() {
        return platform.GetWindowScaleDPI();
    }

    /**
     * Get the human-readable, UTF-8 encoded name of the primary monitor
     *
     * @param monitor monitor to evaluate
     * @return Monitor name
     */
    public String GetMonitorName(int monitor) {
        return platform.GetMonitorName(monitor);
    }

    /**
     * Get the clipboard content
     *
     * @return clipboard content
     */
    public String GetClipboardText() {
        return platform.GetClipboardText();
    }

    /**
     * Set clipboard text content
     *
     * @param text clipboard content
     */
    public void SetClipboardText(String text) {
        platform.SetClipboardText(text);
    }

    /**
     * Enable waiting for events on EndDrawing(), no automatic event polling
     */
    public void EnableEventWaiting() {
        window.eventWaiting = true;
    }

    /**
     * Disable waiting for events on EndDrawing(), automatic events polling
     */
    public void DisableEventWaiting() {
        window.eventWaiting = false;
    }

    /**
     * Show the mouse cursor
     */
    public void ShowCursor() {
        platform.ShowCursor();
    }

    /**
     * Hide the mouse cursor
     */
    public void HideCursor() {
        platform.HideCursor();
    }

    /**
     * Check if mouse cursor is not visible
     *
     * @return {@code true} if cursor is hidden
     */
    public boolean IsCursorHidden() {
        return input.mouse.isCursorHidden();
    }

    /**
     * Enable mouse cursor
     */
    public void EnableCursor() {
        platform.EnableCursor();
    }

    /**
     * Disable mouse cursor
     */
    public void DisableCursor() {
        platform.DisableCursor();
    }

    /**
     * Check if cursor is on the current screen.
     *
     * @return {@code true} if cursor is within window bounds
     */
    public boolean IsCursorOnScreen() {
        return input.mouse.isCursorOnScreen();
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Screen Drawing
    //----------------------------------------------------------------------------------

    /**
     * Clear window background
     *
     * @param color Color to fill the background
     */
    public void ClearBackground(Color color) {
        context.rlgl.rlClearColor(color.getR(), color.getG(), color.getB(), color.getA());   // Set clear color
        context.rlgl.rlClearScreenBuffers();                             // Clear current framebuffers
    }

    /**
     * Setup canvas (framebuffer) to start drawing
     */
    public void BeginDrawing() {
        // WARNING: Previously to BeginDrawing() other render textures drawing could happen,
        // consequently the measure for update vs draw is not accurate (only the total frame time is accurate)

        time.current = GetTime();      // Number of elapsed seconds since InitTimer()
        time.update = time.current - time.previous;
        time.previous = time.current;

        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)
        context.rlgl.rlMultMatrixf(MatrixToFloat(window.screenScale)); // Apply screen scaling

        //rlTranslatef(0.375, 0.375, 0);    // HACK to have 2D pixel-perfect drawing on OpenGL 1.1
        // NOTE: Not required with OpenGL 3.3+
    }

    /**
     * End canvas drawing and swap buffers (double buffering)
     */
    public void EndDrawing() {
        context.rlgl.rlDrawRenderBatchActive();      // Update and draw internal render batch

        if (SUPPORT_AUTOMATION_EVENTS) {
            if (automationEventRecording) {
                RecordAutomationEvent(); // Event Recording
            }
        }

        if (!SUPPORT_CUSTOM_FRAME_CONTROL) {
            SwapScreenBuffer();                  // Copy back buffer to front buffer (screen)

            // Frame time control system
            time.current = GetTime();
            time.draw = time.current - time.previous;
            time.previous = time.current;

            time.frame = time.update + time.draw;

            // Wait for some milliseconds...
            if (time.frame < time.target) {
                WaitTime((float) (time.target - time.frame));

                time.current = GetTime();
                double waitTime = time.current - time.previous;
                time.previous = time.current;

                time.frame += waitTime;    // Total frame time: update + draw + wait
            }

            PollInputEvents();      // Poll user events (before next frame update)
        }

        if (SUPPORT_SCREEN_CAPTURE) {
            if (IsKeyPressed(KEY_F12)) {
                TakeScreenshot(context.text.TextFormat("screenshot%03d.png", screenshotCounter));
                screenshotCounter++;
            }
        }

        time.frameCounter++;
    }

    /**
     * Initialize 2D mode with custom camera
     *
     * @param camera rendering camera
     */
    public void BeginMode2D(Camera2D camera) {
        context.rlgl.rlDrawRenderBatchActive();                         // Draw Buffers (Only OpenGL 3+ and ES2)

        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)

        // Apply 2d camera transformation to modelview
        context.rlgl.rlMultMatrixf(MatrixToFloat(GetCameraMatrix2D(camera)));
    }

    /**
     * Ends 2D mode with custom camera
     */
    public void EndMode2D() {
        context.rlgl.rlDrawRenderBatchActive();                         // Draw Buffers (Only OpenGL 3+ and ES2)

        context.rlgl.rlLoadIdentity();                                  // Reset current matrix (modelview)
        if (context.rlgl.rlGetActiveFramebuffer() == 0) {
            context.rlgl.rlMultMatrixf(MatrixToFloat(window.screenScale)); // Apply screen scaling if required
        }
    }

    /**
     * Initializes 3D mode with custom camera
     *
     * @param camera rendering camera
     */
    public void BeginMode3D(Camera3D camera) {
        context.rlgl.rlDrawRenderBatchActive();          // Draw Buffers (Only OpenGL 3+ and ES2)

        context.rlgl.rlMatrixMode(RL_PROJECTION);        // Switch to projection matrix
        context.rlgl.rlPushMatrix();                     // Save previous matrix, which contains the settings for the 2d ortho projection
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (projection)

        float aspect = (float) window.currentFbo.width / (float) window.currentFbo.height;

        if (camera.projection == CAMERA_PERSPECTIVE) {
            // Setup perspective projection
            double top = context.rlgl.rlGetCullDistanceNear() * Math.tan(camera.fovy * 0.5 * DEG2RAD);
            double right = top * aspect;

            context.rlgl.rlFrustum(-right, right, -top, top, context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());
        }
        else if (camera.projection == CAMERA_ORTHOGRAPHIC) {
            // Setup orthographic projection
            double top = camera.fovy / 2.0;
            double right = top * aspect;

            context.rlgl.rlOrtho(-right, right, -top, top, context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());
        }

        // NOTE: zNear and zFar values are important when computing depth buffer values

        context.rlgl.rlMatrixMode(RL_MODELVIEW);         // Switch back to modelview matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)

        // Setup rCamera view
        Matrix matView = MatrixLookAt(camera.position, camera.target, camera.up);
        context.rlgl.rlMultMatrixf(MatrixToFloat(matView));      // Multiply modelview matrix by view matrix (camera)
        context.rlgl.rlEnableDepthTest();                // Enable DEPTH_TEST for 3D
    }

    /**
     * Ends 3D mode and returns to default 2D orthographic mode
     */
    public void EndMode3D() {
        context.rlgl.rlDrawRenderBatchActive();                         // Process internal buffers (update + draw)

        context.rlgl.rlMatrixMode(RL_PROJECTION);        // Switch to projection matrix
        context.rlgl.rlPopMatrix();                      // Restore previous matrix (projection) from matrix stack

        context.rlgl.rlMatrixMode(RL_MODELVIEW);         // Switch back to modelview matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)

        if (context.rlgl.rlGetActiveFramebuffer() == 0) {
            context.rlgl.rlMultMatrixf(MatrixToFloat(window.screenScale)); // Apply screen scaling if required
        }

        context.rlgl.rlDisableDepthTest();               // Disable DEPTH_TEST for 2D
    }

    /**
     * Initializes render texture for drawing
     *
     * @param target render texture target
     */
    public void BeginTextureMode(RenderTexture target) {
        context.rlgl.rlDrawRenderBatchActive();                         // Draw Buffers (Only OpenGL 3+ and ES2)

        context.rlgl.rlEnableFramebuffer(target.getId());     // Enable render target

        // Set viewport and RLGL internal framebuffer size
        context.rlgl.rlViewport(0, 0, target.texture.width, target.texture.height);
        context.rlgl.rlSetFramebufferWidth(target.texture.width);
        context.rlgl.rlSetFramebufferHeight(target.texture.height);

        context.rlgl.rlMatrixMode(RL_PROJECTION);        // Switch to projection matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (projection)

        // Set orthographic projection to current framebuffer size
        // NOTE: Configured top-left corner as (0, 0)
        context.rlgl.rlOrtho(0, target.texture.width, target.texture.height, 0, 0.0f, 1.0f);

        context.rlgl.rlMatrixMode(RL_MODELVIEW);         // Switch back to modelview matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)

        //context.rlgl.rlScalef(0.0f, -1.0f, 0.0f);      // Flip Y-drawing (?)

        // Setup current width/height for proper aspect ratio
        // calculation when using BeginTextureMode()
        window.currentFbo.setWidth(target.texture.width);
        window.currentFbo.setHeight(target.texture.height);
        window.usingFbo = true;
    }

    /**
     * Ends drawing to render texture
     */
    public void EndTextureMode() {
        context.rlgl.rlDrawRenderBatchActive();                 // Draw Buffers (Only OpenGL 3+ and ES2)

        context.rlgl.rlDisableFramebuffer();     // Disable render target (fbo)

        // Set viewport to default framebuffer size
        SetupViewport(window.render.width, window.render.height);

        // Go back to the modelview state from BeginDrawing, back to the main framebuffer
        context.rlgl.rlMatrixMode(RL_MODELVIEW);     // Switch back to modelview matrix
        context.rlgl.rlLoadIdentity();               // Reset current matrix (modelview)
        context.rlgl.rlMultMatrixf(MatrixToFloat(window.screenScale)); // Apply screen scaling if required

        // Reset current screen size
        window.currentFbo.width = window.render.width;
        window.currentFbo.height = window.render.height;
        window.usingFbo = false;
    }

    /**
     * Begin custom shader mode
     *
     * @param shader Shader to render
     */
    public void BeginShaderMode(Shader shader) {
        context.rlgl.rlSetShader(shader.getId(), shader.getLocs());
    }

    /**
     * End custom shader mode and return to default shader
     */
    public void EndShaderMode() {
        context.rlgl.rlSetShader(context.rlgl.rlGetShaderIdDefault(), context.rlgl.rlGetShaderLocsDefault());
    }

    /**
     * Begin blending mode (alpha, additive, multiplied)<br/>
     * NOTE: Only 3 blending modes supported, default blend mode is alpha
     *
     * @param mode
     */
    public void BeginBlendMode(rlBlendMode mode) {
        context.rlgl.rlSetBlendMode(mode);
    }

    /**
     * End blending mode <br/>
     * Resets to default blending mode (alpha blending)
     */
    public void EndBlendMode() {
        context.rlgl.rlSetBlendMode(BLEND_ALPHA);
    }

    /**
     * Begin scissor mode (define screen area for following drawing)<br/>
     *
     * @param x      x coordinate for the top-left of the screen area
     * @param y      y coordinate for the top-left of the screen area
     * @param width  width of the screen area
     * @param height height of the screen area
     */
    public void BeginScissorMode(int x, int y, int width, int height) {
        context.rlgl.rlDrawRenderBatchActive(); // Force drawing elements

        context.rlgl.rlEnableScissorTest();

        if (__APPLE__) {
            if (!window.usingFbo) {
                Vector2 scale = GetWindowScaleDPI();

                context.rlgl.rlScissor((int) (x * scale.x), (int) (GetScreenHeight() * scale.y - (((y + height) * scale.y))), (int) (width * scale.x), (int) (height * scale.y));
            }
        }
        else {
            if (!window.usingFbo) {
                if ((window.flags & FLAG_WINDOW_HIGHDPI) > 0) {
                    Vector2 scale = GetWindowScaleDPI();
                    context.rlgl.rlScissor((int) (x * scale.x), (int) (window.currentFbo.height - (y + height) * scale.y), (int) (width * scale.x), (int) (height * scale.y));
                }
            }
            else {
                context.rlgl.rlScissor(x, window.currentFbo.height - (y + height), width, height);
            }
        }

    }

    /**
     * End scissor mode
     */
    public void EndScissorMode() {
        context.rlgl.rlDrawRenderBatchActive(); // Force drawing elements
        context.rlgl.rlDisableScissorTest();
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: VR Stereo Rendering
    //----------------------------------------------------------------------------------

    /**
     * Begin VR drawing configuration
     *
     * @param config <code>VrStereoConfig</code> to use in rendering
     */
    public void BeginVrStereoMode(VrStereoConfig config) {
        context.rlgl.rlEnableStereoRenderer();

        // Set stereo render matrices
        context.rlgl.rlSetMatrixProjectionStereo(config.projection[0], config.projection[1]);
        context.rlgl.rlSetMatrixViewOffsetStereo(config.viewOffset[0], config.viewOffset[1]);

    }

    /**
     * End VR drawing process (and desktop mirror)
     */
    public void EndVrStereoMode() {
        context.rlgl.rlDisableStereoRenderer();
    }

    /**
     * Load VR stereo config for VR simulator device parameters
     *
     * @param device
     * @return
     */
    public VrStereoConfig LoadVrStereoConfig(VrDeviceInfo device) {
        VrStereoConfig config = new VrStereoConfig();

        if (!GRAPHICS_API_OPENGL_11) {
            // Compute aspect ratio
            float aspect = ((float) device.gethResolution() * 0.5f) / (float) device.getvResolution();

            // Compute lens parameters
            float lensShift = (device.hScreenSize * 0.25f - device.lensSeparationDistance * 0.5f) / device.hScreenSize;
            config.leftLensCenter[0] = 0.25f + lensShift;
            config.leftLensCenter[1] = 0.5f;
            config.rightLensCenter[0] = 0.75f - lensShift;
            config.rightLensCenter[1] = 0.5f;
            config.leftScreenCenter[0] = 0.25f;
            config.leftScreenCenter[1] = 0.5f;
            config.rightScreenCenter[0] = 0.75f;
            config.rightScreenCenter[1] = 0.5f;

            // Compute distortion scale parameters
            // NOTE: To get lens max radius, lensShift must be normalized to [-1..1]
            float lensRadius = Math.abs(-1.0f - 4.0f * lensShift);
            float lensRadiusSq = lensRadius * lensRadius;
            float distortionScale = device.lensDistortionValues[0] +
                    device.lensDistortionValues[1] * lensRadiusSq +
                    device.lensDistortionValues[2] * lensRadiusSq * lensRadiusSq +
                    device.lensDistortionValues[3] * lensRadiusSq * lensRadiusSq * lensRadiusSq;

            float normScreenWidth = 0.5f;
            float normScreenHeight = 1.0f;
            config.scaleIn[0] = 2.0f / normScreenWidth;
            config.scaleIn[1] = 2.0f / normScreenHeight / aspect;
            config.scale[0] = normScreenWidth * 0.5f / distortionScale;
            config.scale[1] = normScreenHeight * 0.5f * aspect / distortionScale;

            // Fovy is normally computed with: 2*atan2(device.vScreenSize, 2*device.eyeToScreenDistance)
            // ...but with lens distortion it is increased (see Oculus SDK Documentation)
            float fovY = (float) (2.0f * Math.atan2(device.vScreenSize * 0.5f * distortionScale, device.eyeToScreenDistance));     // Really need distortionScale?
            //float fovY = 2.0f * (float) Math.atan2(device.vScreenSize * 0.5f, device.eyeToScreenDistance);

            // Compute camera projection matrices
            float projOffset = 4.0f * lensShift;      // Scaled to projection space coordinates [-1..1]
            Matrix proj = MatrixPerspective(fovY, aspect, context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());

            config.projection[0] = MatrixMultiply(proj, MatrixTranslate(projOffset, 0.0f, 0.0f));
            config.projection[1] = MatrixMultiply(proj, MatrixTranslate(-projOffset, 0.0f, 0.0f));

            // Compute camera transformation matrices
            // NOTE: Camera movement might seem more natural if modeling the head
            // Axis of rotation is the base of the head, so adding some y (base of head to eye level
            // and -z (center of head to eye protrusion) to the camera positions
            config.viewOffset[0] = MatrixTranslate(device.interpupillaryDistance * 0.5f, 0.075f, 0.045f);
            config.viewOffset[1] = MatrixTranslate(-device.interpupillaryDistance * 0.5f, 0.075f, 0.045f);

            // Compute eyes Viewports
            /*
            config.eyeViewportRight[0] = 0;
            config.eyeViewportRight[1] = 0;
            config.eyeViewportRight[2] = device.hResolution/2;
            config.eyeViewportRight[3] = device.vResolution;

            config.eyeViewportLeft[0] = device.hResolution/2;
            config.eyeViewportLeft[1] = 0;
            config.eyeViewportLeft[2] = device.hResolution/2;
            config.eyeViewportLeft[3] = device.vResolution;
            */
        }
        else {
            context.tracelog.TRACELOG(LOG_WARNING, "RLGL: VR Simulator not supported on OpenGL 1.1");
        }

        return config;
    }

    /**
     * Unload VR stereo config properties
     *
     * @param config
     */
    public void UnloadVrStereoConfig(VrStereoConfig config) {
        context.tracelog.TRACELOG(LOG_INFO, "UnloadVrStereoConfig not implemented in rcore");
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Shaders Management
    //----------------------------------------------------------------------------------

    /**
     * Load shader from files and bind default locations
     *
     * @param vsFileName path to vertex shader file, if {@code null} is provided, default vertex shader is used
     * @param fsFileName path to fragment shader file, if {@code null} is provided, default fragment shader is used
     * @return Compiled Shader
     */
    public Shader LoadShader(String vsFileName, String fsFileName) {
        Shader shader = new Shader();

        String vShaderStr = null;
        String fShaderStr = null;

        if (vsFileName != null) {
            try {
                vShaderStr = context.files.LoadFileText(vsFileName);
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }

        if (fsFileName != null) {
            try {
                fShaderStr = context.files.LoadFileText(fsFileName);
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }

        if ((vShaderStr == null) && (fShaderStr == null)) {
            context.tracelog.TRACELOG(LOG_WARNING, "SHADER: Shader files provided are not valid, using default shader");
        }

        shader = LoadShaderFromMemory(vShaderStr, fShaderStr);

        return shader;
    }

    /**
     * Load shader from code strings and bind default locations
     *
     * @param vsCode vertex shader code
     * @param fsCode fragment shader code
     * @return Compiled Shader
     */
    public Shader LoadShaderFromMemory(String vsCode, String fsCode) {
        Shader shader = new Shader();

        shader.id = context.rlgl.rlLoadShaderProgram(vsCode, fsCode);
        if (shader.id == 0) {
            // Shader could not be loaded but still loading the location points to avoid potential crashes
            // NOTE: All locations set to -1 (no location found)
            shader.locs = new int[RL_MAX_SHADER_LOCATIONS];
            Arrays.fill(shader.locs, -1);
        }
        else if (shader.id == context.rlgl.rlGetShaderIdDefault()) {
            shader.locs = context.rlgl.rlGetShaderLocsDefault();
        }
        else if (shader.getId() > 0) {
            // Default shader attrib locations have been fixed before linking:
            //          vertex position location    = 0
            //          vertex texcoord location    = 1
            //          vertex normal location      = 2
            //          vertex color location       = 3
            //          vertex tangent location     = 4
            //          vertex texcoord2 location   = 5
            //          vertex boneIds location     = 6
            //          vertex boneWeights location = 7

            // NOTE: If any location is not found, loc point becomes -1
            shader.locs = new int[RL_MAX_SHADER_LOCATIONS];

            // Load shader locations array
            // NOTE: All locations set to -1 (no location)
            Arrays.fill(shader.locs, -1);

            // Get handles to GLSL input attribute locations
            shader.locs[SHADER_LOC_VERTEX_POSITION.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_POSITION);
            shader.locs[SHADER_LOC_VERTEX_TEXCOORD01.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_TEXCOORD);
            shader.locs[SHADER_LOC_VERTEX_TEXCOORD02.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_TEXCOORD2);
            shader.locs[SHADER_LOC_VERTEX_NORMAL.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_NORMAL);
            shader.locs[SHADER_LOC_VERTEX_TANGENT.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_TANGENT);
            shader.locs[SHADER_LOC_VERTEX_COLOR.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_COLOR);
            shader.locs[SHADER_LOC_VERTEX_BONEIDS.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_BONEINDICES);
            shader.locs[SHADER_LOC_VERTEX_BONEWEIGHTS.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_BONEWEIGHTS);
            shader.locs[SHADER_LOC_VERTEX_INSTANCETRANSFORM.GetLocation()] = context.rlgl.rlGetLocationAttrib(shader.id, RL_DEFAULT_SHADER_ATTRIB_NAME_INSTANCETRANSFORM);


            // Get handles to GLSL uniform locations (vertex shader)
            shader.locs[SHADER_LOC_MATRIX_MVP.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_MVP);
            shader.locs[SHADER_LOC_MATRIX_VIEW.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_VIEW);
            shader.locs[SHADER_LOC_MATRIX_PROJECTION.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_PROJECTION);
            shader.locs[SHADER_LOC_MATRIX_MODEL.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_MODEL);
            shader.locs[SHADER_LOC_MATRIX_NORMAL.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_NORMAL);
            shader.locs[SHADER_LOC_MATRIX_BONETRANSFORMS.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_BONEMATRICES);

            // Get handles to GLSL uniform locations (fragment shader)
            shader.locs[SHADER_LOC_COLOR_DIFFUSE.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_UNIFORM_NAME_COLOR);
            shader.locs[SHADER_LOC_MAP_DIFFUSE.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_SAMPLER2D_NAME_TEXTURE0);  // SHADER_LOC_MAP_ALBEDO
            shader.locs[SHADER_LOC_MAP_SPECULAR.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_SAMPLER2D_NAME_TEXTURE1); // SHADER_LOC_MAP_METALNESS
            shader.locs[SHADER_LOC_MAP_NORMAL.GetLocation()] = context.rlgl.rlGetLocationUniform(shader.id, RL_DEFAULT_SHADER_SAMPLER2D_NAME_TEXTURE2);
        }

        return shader;
    }

    /**
     * Check if a shader is valid (i.e. loaded on GPU)
     *
     * @param shader Shader to check
     * @return {@code true} if shader is valid
     */
    public boolean IsShaderValid(Shader shader) {
        return ((shader.id > 0) &&          // Validate shader id (GPU loaded successfully)
                (shader.locs != null));     // Validate memory has been allocated for default shader locations

        // The following locations are tried to be set automatically (locs[i] >= 0),
        // any of them can be checked for validation but the only mandatory one is, afaik, SHADER_LOC_VERTEX_POSITION
        // NOTE: Users can also manually setup their own attributes/uniforms and do not use the default raylib ones

        // Vertex shader attribute locations (default)
        // shader.locs[SHADER_LOC_VERTEX_POSITION]      // Set by default internal shader
        // shader.locs[SHADER_LOC_VERTEX_TEXCOORD01]    // Set by default internal shader
        // shader.locs[SHADER_LOC_VERTEX_TEXCOORD02]
        // shader.locs[SHADER_LOC_VERTEX_NORMAL]
        // shader.locs[SHADER_LOC_VERTEX_TANGENT]
        // shader.locs[SHADER_LOC_VERTEX_COLOR]         // Set by default internal shader

        // Vertex shader uniform locations (default)
        // shader.locs[SHADER_LOC_MATRIX_MVP]           // Set by default internal shader
        // shader.locs[SHADER_LOC_MATRIX_VIEW]
        // shader.locs[SHADER_LOC_MATRIX_PROJECTION]
        // shader.locs[SHADER_LOC_MATRIX_MODEL]
        // shader.locs[SHADER_LOC_MATRIX_NORMAL]

        // Fragment shader uniform locations (default)
        // shader.locs[SHADER_LOC_COLOR_DIFFUSE]        // Set by default internal shader
        // shader.locs[SHADER_LOC_MAP_DIFFUSE]          // Set by default internal shader
        // shader.locs[SHADER_LOC_MAP_SPECULAR]
        // shader.locs[SHADER_LOC_MAP_NORMAL]
    }

    /**
     * Unload shader from GPU memory (VRAM)
     *
     * @param shader Shader to free
     */
    public void UnloadShader(Shader shader) {
        if (shader.getId() != context.rlgl.rlGetShaderIdDefault()) {
            context.rlgl.rlUnloadShaderProgram(shader.getId());
            shader.setLocs(null);
        }
    }

    /**
     * Get shader uniform location
     *
     * @param shader      Shader to evaluate
     * @param uniformName Name of uniform to locate
     * @return position of shader uniform
     */
    public int GetShaderLocation(Shader shader, String uniformName) {
        return context.rlgl.rlGetLocationUniform(shader.getId(), uniformName);
    }

    /**
     * Get shader attribute location
     *
     * @param shader     Shader to evaluate
     * @param attribName Name of attribute to locate
     * @return position of shader attribute
     */
    public int GetShaderLocationAttrib(Shader shader, String attribName) {
        return context.rlgl.rlGetLocationAttrib(shader.id, attribName);
    }

    /**
     * Set shader uniform value
     *
     * @param shader
     * @param locIndex
     * @param value
     * @param uniformType
     */
    public void SetShaderValue(Shader shader, int locIndex, float[] value, rlShaderUniformDataType uniformType) {
        SetShaderValueV(shader, locIndex, value, uniformType);
    }

    /**
     * Set shader uniform value vector
     *
     * @param shader
     * @param locIndex
     * @param value
     * @param uniformType
     */
    public void SetShaderValueV(Shader shader, int locIndex, float[] value, rlShaderUniformDataType uniformType) {
        if (locIndex > -1) {
            context.rlgl.rlEnableShader(shader.getId());
            context.rlgl.rlSetUniform(locIndex, value, uniformType);
            //rlDisableShader();      // Avoid resting current shader program, in case other uniforms are set
        }
    }

    /**
     * Set shader uniform value (matrix 4x4)
     *
     * @param shader
     * @param locIndex
     * @param mat
     */
    public void SetShaderValueMatrix(Shader shader, int locIndex, Matrix mat) {
        if (locIndex > -1) {
            context.rlgl.rlEnableShader(shader.getId());
            context.rlgl.rlSetUniformMatrix(locIndex, mat);
            //rlDisableShader();    // Avoid resting current shader program, in case other uniforms are set
        }
    }

    // Set shader uniform value for texture
    public void SetShaderValueTexture(Shader shader, int locIndex, Texture2D texture) {
        if (locIndex > -1) {
            context.rlgl.rlEnableShader(shader.getId());
            context.rlgl.rlSetUniformSampler(locIndex, texture.getId());
            //rlDisableShader();    // Avoid resting current shader program, in case other uniforms are set
        }
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Screen-space Queries
    //----------------------------------------------------------------------------------

    /**
     * Get a ray trace from screen position (e.g. mouse)
     *
     * @param position
     * @param camera
     * @return
     */
    public Ray GetScreenToWorldRay(Vector2 position, Camera3D camera) {
        Ray ray = GetScreenToWorldRayEx(position, camera, GetScreenWidth(), GetScreenHeight());

        return ray;
    }

    /**
     * Get a ray trace from the screen position (e.g. mouse) within a specific section of the screen
     *
     * @param position
     * @param camera
     * @return
     */
    public Ray GetScreenToWorldRayEx(Vector2 position, Camera3D camera, int width, int height) {
        Ray ray = new Ray();

        // Calculate normalized device coordinates
        // NOTE: y value is negative
        float x = (2.0f * position.x) / (float) width - 1.0f;
        float y = 1.0f - (2.0f * position.y) / (float) height;
        float z = 1.0f;

        // Store values in a vector
        Vector3 deviceCoords = new Vector3(x, y, z);

        // Calculate view matrix from camera look at
        Matrix matView = MatrixLookAt(camera.position, camera.target, camera.up);

        Matrix matProj = MatrixIdentity();

        if (camera.projection == CAMERA_PERSPECTIVE) {
            // Calculate projection matrix from perspective
            matProj = MatrixPerspective(camera.fovy * DEG2RAD, ((double) width / (double) height), context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());
        }
        else if (camera.projection == CAMERA_ORTHOGRAPHIC) {
            float aspect = (float) width / (float) height;
            double top = camera.fovy / 2.0;
            double right = top * aspect;

            // Calculate projection matrix from orthographic
            matProj = MatrixOrtho(-right, right, -top, top, 0.01, 1000.0);
        }

        // Unproject far/near points
        Vector3 nearPoint = Vector3Unproject(new Vector3(deviceCoords.x, deviceCoords.y, 0.0f), matProj, matView);
        Vector3 farPoint = Vector3Unproject(new Vector3(deviceCoords.x, deviceCoords.y, 1.0f), matProj, matView);

        // Unproject the mouse cursor in the near plane
        // It is needed as the source position because orthographic projects,
        // compared to perspective doesn't have a convergence point,
        // meaning that the "eye" of the camera is more like a plane than a point
        Vector3 cameraPlanePointerPos = Vector3Unproject(new Vector3(deviceCoords.x, deviceCoords.y, -1.0f), matProj, matView);

        // Calculate normalized direction vector
        Vector3 direction = Vector3Normalize(Vector3Subtract(farPoint, nearPoint));

        if (camera.projection == CAMERA_PERSPECTIVE) {
            ray.position = camera.position;
        }
        else if (camera.projection == CAMERA_ORTHOGRAPHIC) {
            ray.position = cameraPlanePointerPos;
        }

        // Apply calculated vectors to ray
        ray.direction = direction;

        return ray;
    }

    /**
     * Get transform matrix for camera
     *
     * @param camera camera to evaluate
     * @return transform matrix
     */
    public Matrix GetCameraMatrix(Camera3D camera) {
        Matrix mat = MatrixLookAt(camera.position, camera.target, camera.up);

        return mat;
    }

    /**
     * Returns camera 2D transform matrix
     *
     * @param camera 2D camera to evaluate
     * @return Transform matrix
     */
    public Matrix GetCameraMatrix2D(Camera2D camera) {
        Matrix matTransform = new Matrix();
        // The camera in world-space is set by
        //   1. Move it to target
        //   2. Rotate by -rotation and scale by (1/zoom)
        //      When setting higher scale, it's more intuitive for the world to become bigger (= camera become smaller),
        //      not for the camera getting bigger, hence the invert. Same deal with rotation
        //   3. Move it by (-offset);
        //      Offset defines target transform relative to screen, but since effectively "moving" screen (camera)
        //      it needs to be moved into opposite direction (inverse transform)

        // Having camera transform in world-space, inverse of it gives the modelview transform
        // Since (A*B*C)' = C'*B'*A', the modelview is
        //   1. Move to offset
        //   2. Rotate and Scale
        //   3. Move by -target
        Matrix matOrigin = MatrixTranslate(-camera.target.x, -camera.target.y, 0.0f);
        Matrix matRotation = MatrixRotate(new Vector3(0.0f, 0.0f, 1.0f), camera.rotation * DEG2RAD);
        Matrix matScale = MatrixScale(camera.zoom, camera.zoom, 1.0f);
        Matrix matTranslation = MatrixTranslate(camera.offset.x, camera.offset.y, 0.0f);

        matTransform = MatrixMultiply(MatrixMultiply(matOrigin, MatrixMultiply(matScale, matRotation)), matTranslation);

        return matTransform;
    }

    /**
     * Returns the screen space position from a 3d world space position
     *
     * @param position
     * @param camera
     * @return
     */
    public Vector2 GetWorldToScreen(Vector3 position, Camera3D camera) {
        return GetWorldToScreenEx(position, camera, GetScreenWidth(), GetScreenHeight());
    }

    /**
     * Returns size position for a 3d world space position (useful for texture drawing)
     *
     * @param position
     * @param camera
     * @param width
     * @param height
     * @return
     */
    public Vector2 GetWorldToScreenEx(Vector3 position, Camera3D camera, int width, int height) {
        // Calculate projection matrix (from perspective instead of frustum
        Matrix matProj = MatrixIdentity();

        if (camera.projection == CAMERA_PERSPECTIVE) {
            // Calculate projection matrix from perspective
            matProj = MatrixPerspective(camera.fovy * DEG2RAD, ((double) width / (double) height), context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());
        }
        else if (camera.projection == CAMERA_ORTHOGRAPHIC) {
            float aspect = (float) window.screen.width / (float) window.screen.height;
            double top = camera.fovy / 2.0;
            double right = top * aspect;

            // Calculate projection matrix from orthographic
            matProj = MatrixOrtho(-right, right, -top, top, context.rlgl.rlGetCullDistanceNear(), context.rlgl.rlGetCullDistanceFar());
        }

        // Calculate view matrix from camera look at (and transpose it)
        Matrix matView = MatrixLookAt(camera.position, camera.position, camera.up);

        // Convert world position vector to quaternion
        Quaternion worldPos = new Quaternion(position.x, position.y, position.getZ(), 1.0f);

        // Transform world position to view
        worldPos = QuaternionTransform(worldPos, matView);

        // Transform result to projection (clip space position)
        worldPos = QuaternionTransform(worldPos, matProj);

        // Calculate normalized device coordinates (inverted y)
        Vector3 ndcPos = new Vector3(worldPos.x / worldPos.getW(), -worldPos.y / worldPos.getW(),
                                     worldPos.getZ() / worldPos.getW());

        // Calculate 2d screen position vector
        Vector2 screenPosition = new Vector2((ndcPos.x + 1.0f) / 2.0f * (float) width,
                                             (ndcPos.y + 1.0f) / 2.0f * (float) height);

        return screenPosition;
    }

    /**
     * Returns the screen space position for a 2d camera world space position
     *
     * @param position
     * @param camera
     * @return
     */
    public Vector2 GetWorldToScreen2D(Vector2 position, Camera2D camera) {
        Matrix matCamera = GetCameraMatrix2D(camera);
        Vector3 transform = Vector3Transform(new Vector3(position.x, position.y, 0), matCamera);

        return new Vector2(transform.x, transform.y);
    }

    /**
     * Returns the world space position for a 2d camera screen space position
     *
     * @param position
     * @param camera
     * @return
     */
    public Vector2 GetScreenToWorld2D(Vector2 position, Camera2D camera) {
        Matrix invMatCamera = MatrixInvert(GetCameraMatrix2D(camera));
        Vector3 transform = Vector3Transform(new Vector3(position.x, position.y, 0), invMatCamera);

        return new Vector2(transform.x, transform.y);
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Timing
    //----------------------------------------------------------------------------------

    /**
     * Set target FPS (maximum)
     *
     * @param fps FPS limit
     */
    public void SetTargetFPS(int fps) {
        if (fps < 1) {
            time.setTarget(0.0f);
        }
        else {
            time.setTarget(1.0 / (double) fps);
        }

        context.tracelog.TRACELOG(LOG_INFO, "TIMER: Target time per frame: " + time.getTarget() * 1000.0f + " milliseconds");
    }

    /**
     * Returns current FPS
     * NOTE: Calculating an average frame rate
     *
     * @return Current average frame rate
     */
    public int GetFPS() {
        int fps = 0;

        if (!SUPPORT_CUSTOM_FRAME_CONTROL) {
            int FPS_CAPTURE_FRAMES_COUNT = 30;      // 30 captures
            float FPS_AVERAGE_TIME_SECONDS = 0.5f;     // 500 milliseconds
            float FPS_STEP = (FPS_AVERAGE_TIME_SECONDS / FPS_CAPTURE_FRAMES_COUNT);

            float fpsFrame = GetFrameTime();

            // If resetting the window, reset the FPS info
            if (time.frameCounter == 0) {
                average = 0;
                last = 0;
                index = 0;

                for (int i = 0; i < FPS_CAPTURE_FRAMES_COUNT; i++) {
                    history[i] = 0;
                }
            }

            if (fpsFrame != 0) {
                if ((GetTime() - last) > FPS_STEP) {
                    last = (float)GetTime();
                    index = (index + 1)%FPS_CAPTURE_FRAMES_COUNT;
                    average -= history[index];
                    history[index] = fpsFrame/FPS_CAPTURE_FRAMES_COUNT;
                    average += history[index];
                }

                fps = Math.round(1.0f/average);
            }
            else {
                fps = 0;
            }
        }

        return fps;
    }

    /**
     * Returns time in seconds for last frame drawn
     *
     * @return Seconds taken for last frame
     */
    public float GetFrameTime() {
        return (float) time.getFrame();
    }

    /**
     * Get elapsed time measure in seconds since InitTimer()<br/>
     * NOTE: On PLATFORM_DESKTOP InitTimer() is called on InitWindow()<br/>
     * NOTE: On PLATFORM_DESKTOP, timer is initialized on glfwInit()
     *
     * @return Time program has been running in seconds
     */
    public double GetTime() {
        return glfwGetTime();
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Custom frame control
    //----------------------------------------------------------------------------------

    /**
     * Wait for some time (stop program execution)
     *
     * @param seconds Time to wait in seconds
     */
    public void WaitTime(double seconds) {
        if (seconds < 0) {
            return;    // Security check
        }
        double destinationTime = 0;

        if (SUPPORT_BUSY_WAIT_LOOP || SUPPORT_PARTIALBUSY_WAIT_LOOP) {
            destinationTime = GetTime() + seconds;
        }

        if (SUPPORT_BUSY_WAIT_LOOP) {
            while (GetTime() < destinationTime) {
            }
        }
        else {
            double sleepSeconds;
            if (SUPPORT_PARTIALBUSY_WAIT_LOOP) {
                sleepSeconds = seconds - seconds * 0.05;  // NOTE: Reserve a percentage of the time for busy waiting
            }
            else {
                sleepSeconds = seconds;
            }

            // System halt function
            try {
                TimeUnit.SECONDS.sleep((long) sleepSeconds);
            }
            catch (InterruptedException e) {
                throw new RuntimeException(e);
            }

            if (SUPPORT_PARTIALBUSY_WAIT_LOOP) {
                while (GetTime() < destinationTime) {
                }
            }
        }
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Misc
    //----------------------------------------------------------------------------------

    /**
     * Set the seed for the random number generator
     *
     * @param seed RNG seed
     */
    public void SetRandomSeed(long seed) {
        random.setSeed(seed);
    }

    /**
     * Returns a random value between min and max (both included)
     *
     * @param min Minimum value of random number
     * @param max Maximum value of random number
     * @return Random value between the <code>min</code> and <code>max</code>
     */
    public int GetRandomValue(int min, int max) {
        if (min > max) {
            int tmp = max;
            max = min;
            min = tmp;
        }

        return (int) (random.nextDouble() * (max - min + 1) + min);
    }

    /**
     * Load random values sequence, no values repeated
     *
     * @param count Number of random values to generate
     * @param min Minimum value of random number
     * @param max Maximum value of random number
     * @return {@code int[]} of random values between the <code>min</code> and <code>max</code>
     */
    public int[] LoadRandomSequence(int count, int min, int max) {
        int[] values = new int[count];

        // Security check
        if (count > (Math.abs(max - min) + 1)) {
            return null;
        }

        int value;
        boolean dupValue;

        for (int i = 0; i < count; ) {
            value = GetRandomValue(min, max);
            dupValue = false;

            for (int j = 0; j < i; j++) {
                if (values[j] == value) {
                    dupValue = true;
                    break;
                }
            }

            if (!dupValue) {
                values[i] = value;
                i++;
            }
        }

        return values;
    }

    /**
     * Unload random values sequence
     */
    @Contract(mutates = "param")
    public void UnloadRandomSequence(@SuppressWarnings({"ReassignedVariable", "ParameterCanBeLocal"}) int[] sequence) {
        // noinspection UnusedAssignment
        sequence = null;
    }

    /**
     * Takes a screenshot of current screen (saved a .png)<br/>
     * NOTE: This function could work in any platform but some platforms: PLATFORM_ANDROID and PLATFORM_WEB have their own internal file-systems,
     * to download image to user file-system some additional mechanism is required
     *
     * @param fileName Location to save the screenshot
     */
    public void TakeScreenshot(String fileName) {
        if (SUPPORT_MODULE_RTEXTURES) {
            if (fileName.contains("\\")) {
                context.tracelog.TRACELOG(LOG_WARNING, "SYSTEM: Provided fileName could be potentially malicious, avoid [\\'] character");
                return;
            }

            Vector2 scale = GetWindowScaleDPI();

            byte[] imgData = context.rlgl.rlReadScreenPixels((int) ((float) window.render.width * scale.x), (int) ((float) window.render.height * scale.y));
            Image image = new Image(imgData, window.render.width, window.render.height, PIXELFORMAT_UNCOMPRESSED_R8G8B8A8, 1);

            String path = context.files.GetWorkingDirectory() + fileName;

            context.textures.ExportImage(image, path); // WARNING: Module required: rtextures

            context.tracelog.TRACELOG(LOG_INFO, "SYSTEM: [" + path + "] Screenshot taken successfully");
        }
        else {
            context.tracelog.TRACELOG(LOG_WARNING, "IMAGE: ExportImage() requires module: rtextures");
        }
    }

    /**
     * Setup window configuration flags (view FLAGS)<br/>
     * NOTE: This function is expected to be called before window creation, because it sets up some flags for the window creation process.<br/>
     * To configure window states after creation, just use SetWindowState()
     *
     * @param flags
     */
    public void SetConfigFlags(int flags) {
        if (window.ready) {
            context.tracelog.TRACELOG(LOG_WARNING, "WINDOW: SetConfigFlags called after window initialization, Use \"SetWindowState\" to set flags instead");
        }

        // Selected flags are set but not evaluated at this point,
        // flag evaluation happens at InitWindow() or SetWindowState()
        window.flags |= flags;
    }

    /**
     * Open URL
     * @param url
     */
    public void OpenURL(String url) {
        platform.OpenURL(url);
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Logging system
    //----------------------------------------------------------------------------------

    public void SetTraceLogCallback(TraceLog callback) {
        context.tracelog = callback;
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: File System management
    //----------------------------------------------------------------------------------

    /*
     * All file system related functions have been moved to the FileIO module
     */

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Compression and Encoding
    //----------------------------------------------------------------------------------

    //TODO: 3/20/21

    /**
     * Compress data
     * @param uncompressedData
     * @return
     */
    public byte[] CompressData(byte[] uncompressedData) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             DeflaterOutputStream dos = new DeflaterOutputStream(baos)) {
            dos.write(uncompressedData);
            dos.flush();
            dos.finish();
            return baos.toByteArray();
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Decompress data
     * @param compressedData
     * @return
     */
    public byte[] DecompressData(byte[] compressedData) {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(compressedData);
             InflaterInputStream iis = new InflaterInputStream(bais);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            byte[] buffer = new byte[1024];
            int len;
            while ((len = iis.read(buffer)) > 0) {
                baos.write(buffer, 0, len);
            }
            return baos.toByteArray();
        }
        catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Encode data to Base64 string
     *
     * @param data
     * @return
     */
    public byte[] EncodeDataBase64(byte[] data) {
        char[] base64encodeTable = {
                'A', 'B', 'C', 'D', 'E', 'F', 'G', 'H', 'I', 'J', 'K', 'L', 'M', 'N', 'O', 'P', 'Q', 'R', 'S', 'T', 'U', 'V', 'W', 'X',
                'Y', 'Z', 'a', 'b', 'c', 'd', 'e', 'f', 'g', 'h', 'i', 'j', 'k', 'l', 'm', 'n', 'o', 'p', 'q', 'r', 's', 't', 'u', 'v',
                'w', 'x', 'y', 'z', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9', '+', '/'
        };

        int[] modTable = {0, 2, 1};

        int outputLength = 4 * ((data.length + 2) / 3);

        byte[] encodedData = new byte[outputLength];

        if (encodedData == null) {
            return null;
        }

        for (int i = 0, j = 0; i < data.length; ) {
            int octetA = (i < data.length) ? data[i++] : 0;
            int octetB = (i < data.length) ? data[i++] : 0;
            int octetC = (i < data.length) ? data[i++] : 0;

            int triple = (octetA << 0x10) + (octetB << 0x08) + octetC;

            encodedData[j++] = (byte) base64encodeTable[(triple >> 3 * 6) & 0x3F];
            encodedData[j++] = (byte) base64encodeTable[(triple >> 2 * 6) & 0x3F];
            encodedData[j++] = (byte) base64encodeTable[(triple >> 6) & 0x3F];
            encodedData[j++] = (byte) base64encodeTable[(triple >> 0) & 0x3F];
        }

        for (int i = 0; i < modTable[data.length % 3]; i++) {
            encodedData[outputLength - 1 - i] = '=';
        }

        return encodedData;
    }

    /**
     * Decode Base64 string data
     *
     * @param data
     * @return
     */
    public byte[] DecodeDataBase64(byte[] data) {
        byte[] base64decodeTable = {
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                0, 0, 0, 62, 0, 0, 0, 63, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
                11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 0, 0, 0, 0, 0, 0, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36,
                37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51
        };

        // Get output size of Base64 input data
        int outLength = 0;
        for (int i = 0; data[4 * i] != 0; i++) {
            if (data[4 * i + 3] == '=') {
                if (data[4 * i + 2] == '=') {
                    outLength += 1;
                }
                else {
                    outLength += 2;
                }
            }
            else {
                outLength += 3;
            }
        }

        // Allocate memory to store decoded Base64 data
        byte[] decodedData = new byte[outLength];

        for (int i = 0; i < outLength / 3; i++) {
            byte a = base64decodeTable[data[4 * i]];
            byte b = base64decodeTable[data[4 * i + 1]];
            byte c = base64decodeTable[data[4 * i + 2]];
            byte d = base64decodeTable[data[4 * i + 3]];

            decodedData[3 * i] = (byte) ((byte) (a << 2) | (b >> 4));
            decodedData[3 * i + 1] = (byte) ((byte) (b << 4) | (c >> 2));
            decodedData[3 * i + 2] = (byte) ((byte) (c << 6) | d);
        }

        if (outLength % 3 == 1) {
            int n = outLength / 3;
            byte a = base64decodeTable[data[4 * n]];
            byte b = base64decodeTable[data[4 * n + 1]];
            decodedData[outLength - 1] = (byte) ((byte) (a << 2) | (b >> 4));
        }
        else if (outLength % 3 == 2) {
            int n = outLength / 3;
            byte a = base64decodeTable[data[4 * n]];
            byte b = base64decodeTable[data[4 * n + 1]];
            byte c = base64decodeTable[data[4 * n + 2]];
            decodedData[outLength - 2] = (byte) ((byte) (a << 2) | (b >> 4));
            decodedData[outLength - 1] = (byte) ((byte) (b << 4) | (c >> 2));
        }

        return decodedData;
    }

    /**
     * Compute CRC32 hash code
     *
     * @param data {@code byte[]} to be hashed using the CRC32 Algorithm
     * @return {@code long} with the value of the CRC32 Checksum
     */
    public long ComputeCRC32(byte[] data) {
        CRC32 crc = new CRC32();
        crc.update(data);

        return crc.getValue();
    }

    /**
     * Compute MD5 hash code
     *
     * @param data {@code byte[]} to be hashed using the MD5 Algorithm
     * @return {@code String} containing the hexadecimal representation of the hash code
     */
    public String ComputeMD5(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");

            byte[] digestedMessage = digest.digest(data);

            StringBuilder hash = new StringBuilder();
            for (byte b : digestedMessage) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hash.append('0');
                }
                hash.append(hex);
            }
            return hash.toString();
        }
        catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Compute SHA-1 hash code
     *
     * @param data {@code byte[]} to be hashed using the SHA-1 Algorithm
     * @return {@code String} containing the hexadecimal representation of the hash code
     */
    public String ComputeSHA1(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");

            byte[] digestedMessage = digest.digest(data);

            StringBuilder hash = new StringBuilder();
            for (byte b : digestedMessage) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hash.append('0');
                }
                hash.append(hex);
            }
            return hash.toString();
        }
        catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Compute SHA-256 hash code
     *
     * @param data {@code byte[]} to be hashed using the SHA-256 Algorithm
     * @return {@code String} containing the hexadecimal representation of the hash code
     */
    public String ComputeSHA256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] digestedMessage = digest.digest(data);

            StringBuilder hash = new StringBuilder();
            for (byte b : digestedMessage) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hash.append('0');
                }
                hash.append(hex);
            }
            return hash.toString();
        }
        catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Automation Events Recording and Playing
    //----------------------------------------------------------------------------------

    /**
     * Load automation events list from file, NULL for empty list, capacity = MAX_AUTOMATION_EVENTS
     */
    public AutomationEventList LoadAutomationEventList(String fileName) {
        // Allocate and empty automation event list, ready to record new events
        AutomationEventList list = new AutomationEventList();

        if(SUPPORT_AUTOMATION_EVENTS) {
            if(fileName == null) {
                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: New empty events list loaded successfully");
            }
            else {
                // Load automation events file (binary)
                /*
                //int dataSize = 0;
                //unsigned char *data = LoadFileData(fileName, &dataSize);
        
                FILE *raeFile = fopen(fileName, "rb");
                unsigned char fileId[4] = { 0 };
        
                fread(fileId, 1, 4, raeFile);
        
                if ((fileId[0] == 'r') && (fileId[1] == 'A') && (fileId[2] == 'E') && (fileId[1] == ' '))
                {
                    fread(&eventCount, sizeof(int), 1, raeFile);
                    TRACELOG(LOG_WARNING, "Events loaded: %d\n", eventCount);
                    fread(events, sizeof(AutomationEvent), eventCount, raeFile);
                }
        
                fclose(raeFile);
                */

                // Load events file (text)
                //unsigned char *buffer = LoadFileText(fileName);
                String fileText = null;
                try {
                    fileText = context.files.LoadFileText(fileName);
                } catch(IOException e) {
                    context.tracelog.TRACELOG(LOG_WARNING, "AUTOMATION: [%s] Issue reading file", fileName);
                }

                if(fileText != null) {
                    int counter = 0;
                    Scanner scanner = new Scanner(fileText);
                    String eventDesc;
                    String buffer;

                    while(scanner.hasNextLine()) {
                        buffer = scanner.nextLine();
                        switch(buffer.charAt(0)) {
                            case 'c':
                                scanner.useDelimiter("c *");
                                list.count = scanner.nextInt();
                                break;
                            case 'e':
                                if(counter < list.capacity) {
                                    scanner.useDelimiter("e *");
                                    list.events[counter].frame = scanner.nextInt();
                                    list.events[counter].type = scanner.nextInt();
                                    list.events[counter].params[0] = scanner.nextInt();
                                    list.events[counter].params[1] = scanner.nextInt();
                                    list.events[counter].params[2] = scanner.nextInt();
                                    list.events[counter].params[3] = scanner.nextInt();
                                    eventDesc = scanner.next();
                                    counter++;
                                }
                                else {
                                    context.tracelog.TRACELOG(LOG_WARNING, "AUTOMATION: Event goes beyond automated list capacity (MAX: %d): %s", list.capacity, buffer);
                                }
                                break;
                            default:
                                break;
                        }
                        scanner.nextLine();
                    }

                    if(counter != list.count) {
                        context.tracelog.TRACELOG(LOG_WARNING, "AUTOMATION: Events read from file [%d] do not mach event count specified [%d]", counter, list.count);
                        list.count = counter;
                    }

                    scanner.close();

                    context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Events file loaded successfully");
                }

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Events loaded from file: %d", list.count);

            }
        }
        return list;
    }

    // Unload automation events list from file
    public void UnloadAutomationEventList(AutomationEventList list) {
        if(SUPPORT_AUTOMATION_EVENTS) {
            list.events = null;
        }
    }

    // Export automation events list as text file
    public boolean ExportAutomationEventList(AutomationEventList list, String fileName) {
        boolean result = false;

        if (SUPPORT_AUTOMATION_EVENTS) {
            // Export events as binary file
            // NOTE: Code not used, only for reference if required in the future
            /*
            if (list.count > 0)
            {
                int binarySize = 4 + sizeof(int) + sizeof(AutomationEvent)*list.count;
                unsigned char *binBuffer = (unsigned char *)RL_CALLOC(binarySize, 1);
                int offset = 0;
                memcpy(binBuffer + offset, "rAE ", 4);
                offset += 4;
                memcpy(binBuffer + offset, &list.count, sizeof(int));
                offset += sizeof(int);
                memcpy(binBuffer + offset, list.events, sizeof(AutomationEvent)*list.count);
                offset += sizeof(AutomationEvent)*list.count;

                result = SaveFileData(TextFormat("%s.rae",fileName), binBuffer, binarySize);
                RL_FREE(binBuffer);
            }
            */

            // Export events as text
            // NOTE: Save to memory buffer and SaveFileText()
            StringBuilder txtData = new StringBuilder();
            // 256 characters per line plus some header
            txtData.append("#\n");
            txtData.append("# Automation events exporter v1.0 - raylib automation events list\n");
            txtData.append("#\n");
            txtData.append("#    c <events_count>\n");
            txtData.append("#    e <frame> <event_type> <param0> <param1> <param2> <param3> // <event_type_name>\n");
            txtData.append("#\n");
            txtData.append("# more info and bugs-report:  github.com/raysan5/raylib\n");
            txtData.append("# feedback and support:       ray[at]raylib.com\n");
            txtData.append("#\n");
            txtData.append("# Copyright (c) 2023-2026 Ramon Santamaria (@raysan5)\n");
            txtData.append("#\n\n");

            // Add events data
            txtData.append(String.format("c %d\n", list.count));
            for(int i = 0; i < list.count; i++) {
                txtData.append(
                        String.format("e %d %d %d %d %d %d // Event: %s\n",
                                list.events[i].frame,
                                list.events[i].type,
                                list.events[i].params[0],
                                list.events[i].params[1],
                                list.events[i].params[2],
                                list.events[i].params[3],
                                AutomationEvent.EventType.values()[list.events[i].type].name()
                        )
                );
            }

            // NOTE: Text data size exported is determined by '\0' (NULL) character
            try {
                result = context.files.SaveFileText(fileName, txtData.toString());
            } catch(IOException e) {
                context.tracelog.TRACELOG(LOG_ERROR, "Failed to save automation events to file: " + fileName);
            }
        }

        return result;
    }

    /**
     * Setup automation event list to record to
     *
     * @param list
     */
    public void SetAutomationEventList(AutomationEventList list) {
        if(SUPPORT_AUTOMATION_EVENTS) {
            currentEventList = list;
        }
    }

    /**
     * Set automation event internal base frame to start recording
     *
     * @param frame
     */
    public void SetAutomationEventBaseFrame(int frame) {
        time.frameCounter = frame;
    }

    /**
     * Start recording automation events (AutomationEventList must be set)
     */
    public void StartAutomationEventRecording() {
        if(SUPPORT_AUTOMATION_EVENTS) {
            automationEventRecording = true;
        }
    }

    /**
     * Stop recording automation events
     */
    public void StopAutomationEventRecording() {
        if(SUPPORT_AUTOMATION_EVENTS) {
            automationEventRecording = false;
        }
    }

    /**
     * Play a recorded automation event
     *
     * @param event
     */
    void PlayAutomationEvent(AutomationEvent event)
    {
        if(SUPPORT_AUTOMATION_EVENTS) {
            // WARNING: When should event be played? After/before/replace PollInputEvents()? -> Up to the user!

            if(!automationEventRecording) {
                switch(event.type) {
                    // Input event
                    case INPUT_KEY_UP:
                        // param[0]: key
                        input.keyboard.currentKeyState[event.params[0]] = false;
                        break;
                    case INPUT_KEY_DOWN:
                        // param[0]: key
                        input.keyboard.currentKeyState[event.params[0]] = true;

                        if(!input.keyboard.previousKeyState[event.params[0]]) {
                            if(input.keyboard.keyPressedQueueCount < MAX_KEY_PRESSED_QUEUE) {
                                // Add character to the queue
                                input.keyboard.keyPressedQueue[input.keyboard.keyPressedQueueCount] = event.params[0];
                                input.keyboard.keyPressedQueueCount++;
                            }
                        }
                    break;
                    case INPUT_MOUSE_BUTTON_UP:
                        // param[0]: key
                        input.mouse.currentButtonState[event.params[0]] = 0;
                        break;
                    case INPUT_MOUSE_BUTTON_DOWN:
                        // param[0]: key
                        input.mouse.currentButtonState[event.params[0]] = 1;
                        break;
                    case INPUT_MOUSE_POSITION:
                        // param[0]: x, param[1]: y
                        input.mouse.currentPosition.x = (float) event.params[0];
                        input.mouse.currentPosition.y = (float) event.params[1];
                    break;
                    case INPUT_MOUSE_WHEEL_MOTION:
                        // param[0]: x delta, param[1]: y delta
                        input.mouse.currentWheelMove.x = (float) event.params[0];
                        input.mouse.currentWheelMove.y = (float) event.params[1];
                    break;
                    case INPUT_TOUCH_UP:
                        // param[0]: id
                        input.touch.currentTouchState[event.params[0]] = false;
                        break;
                    case INPUT_TOUCH_DOWN:
                        // param[0]: id
                        input.touch.currentTouchState[event.params[0]] = true;
                        break;
                    case INPUT_TOUCH_POSITION:
                        // param[0]: id, param[1]: x, param[2]: y
                        input.touch.position[event.params[0]].x = (float) event.params[1];
                        input.touch.position[event.params[0]].y = (float) event.params[2];
                    break;
                    case INPUT_GAMEPAD_CONNECT:
                        // param[0]: gamepad
                        input.gamepad[event.params[0]].setReady(true);
                        break;
                    case INPUT_GAMEPAD_DISCONNECT:
                        // param[0]: gamepad
                        input.gamepad[event.params[0]].setReady(false);
                        break;            // param[0]: gamepad
                    case INPUT_GAMEPAD_BUTTON_UP:
                        // param[0]: gamepad, param[1]: button
                        input.gamepad[event.params[0]].getCurrentButtonState()[event.params[1]] = 0;
                        break;
                    case INPUT_GAMEPAD_BUTTON_DOWN:
                        // param[0]: gamepad, param[1]: button
                        input.gamepad[event.params[0]].getCurrentButtonState()[event.params[1]] = 1;
                        break;
                    case INPUT_GAMEPAD_AXIS_MOTION:
                        // param[0]: gamepad, param[1]: axis, param[2]: delta
                        input.gamepad[event.params[0]].getAxisState()[event.params[1]] = ((float) event.params[2] / 32768.0f);
                    break;
                    case INPUT_GESTURE:
                        if(SUPPORT_GESTURES_SYSTEM) {
                            context.gestures.gesturesData.current = GestureEvent.Gesture.values()[event.params[0]];
                        }
                        break;     // param[0]: gesture (enum Gesture) -> rgestures.h: GESTURES.current
                    // Window event
                    case WINDOW_CLOSE:
                        window.shouldClose = true;
                        break;
                    case WINDOW_MAXIMIZE:
                        MaximizeWindow();
                        break;
                    case WINDOW_MINIMIZE:
                        MinimizeWindow();
                        break;
                    case WINDOW_RESIZE:
                        SetWindowSize(event.params[0], event.params[1]);
                        break;
                    // Custom event
                    case ACTION_TAKE_SCREENSHOT:
                        if(SUPPORT_SCREEN_CAPTURE) {
                            TakeScreenshot(context.text.TextFormat("screenshot%03d.png", screenshotCounter));
                            screenshotCounter++;
                        }
                    break;
                    case ACTION_SETTARGETFPS:
                        SetTargetFPS(event.params[0]);
                        break;
                    default:
                        break;
                }

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION PLAY: Frame: %d | Event type: %d | Event parameters: %d, %d, %d", event.frame, event.type, event.params[0], event.params[1], event.params[2]);
            }
        }
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Input Handling: Keyboard
    //----------------------------------------------------------------------------------

    /**
     * Detect if a key has been pressed once
     * @param key {@code int} keycode to query
     * @return {@code true} if key is pressed
     * @see com.raylib.java.core.input.Keyboard
     */
    public boolean IsKeyPressed(int key) {
        return ((!input.keyboard.getPreviousKeyState()[key]) && (input.keyboard.getCurrentKeyState()[key]));
    }

    /**
     * Detect if a key has been pressed again (Only PLATFORM_DESKTOP)
     *
     * @param key {@code int} keycode to query
     * @return {@code true} if key is pressed following a previous key press event
     */
    public boolean IsKeyPressedRepeat(int key) {
        if ((key > 0) && (key < MAX_KEYBOARD_KEYS)) {
            return input.keyboard.keyRepeatInFrame[key];
        }

        return false;
    }

    /**
     * Detect if a key is being pressed (i.e. held down)
     *
     * @param key {@code int} keycode to query
     * @return {@code true} if key is currently pressed
     */
    public boolean IsKeyDown(int key) {
        return input.keyboard.getCurrentKeyState()[key];
    }

    /**
     * Detect if a key has been released once
     *
     * @param key {@code int} keycode to query
     * @return {@code true} if key had been released following a previous key press event
     */
    public boolean IsKeyReleased(int key) {
        return (input.keyboard.getPreviousKeyState()[key] && !input.keyboard.getCurrentKeyState()[key]);
    }

    /**
     * Detect if a key is NOT being pressed (key not held down)
     *
     * @param key {@code int} keycode to query
     * @return {@code true} if key is not being pressed
     */
    public boolean IsKeyUp(int key) {
        return !input.keyboard.getCurrentKeyState()[key];
    }

    /**
     * Get the last key pressed
     *
     * @return {@code int} keycode of the last key pressed
     */
    public int GetKeyPressed() {
        int value = 0;
        if (input.keyboard.keyPressedQueueCount > 0) {
            // Get character from the queue head
            value = input.keyboard.keyPressedQueue[0];
            // Shift elements 1 step toward the head.
            for (int i = 0; i < (input.keyboard.keyPressedQueueCount - 1); i++) {
                input.keyboard.keyPressedQueue[i] = input.keyboard.keyPressedQueue[i + 1];
            }
        }

        // Reset last character in the queue
        input.keyboard.charPressedQueue[input.keyboard.charPressedQueueCount - 1] = 0;
        input.keyboard.charPressedQueueCount--;

        return value;
    }

    /**
     * Get the last char pressed
     *
     * @return Last {@code char} pressed.
     */
    public char GetCharPressed() {
        char value = 0;

        if (input.keyboard.getCharPressedQueueCount() > 0) {
            // Get character from the queue head
            value = (char) input.keyboard.getCharPressedQueue()[0];

            // Shift elements 1 step toward the head.
            if (input.keyboard.getCharPressedQueueCount() - 1 >= 0) {
                System.arraycopy(input.keyboard.getKeyPressedQueue(), 1, input.keyboard.getKeyPressedQueue(), 0, input.keyboard.getCharPressedQueueCount() - 1);
            }

            // Reset last character in the queue
            input.keyboard.getCharPressedQueue()[input.keyboard.getCharPressedQueueCount()] = 0;
            input.keyboard.setCharPressedQueueCount(input.keyboard.getCharPressedQueueCount() - 1);
        }

        return value;
    }

    /**
     * Set a custom key to exit the program <br/>
     * Default exit key is {@code ESAPE}
     *
     * @param key Keycode to exit the program
     */
    public void SetExitKey(int key) {
        input.keyboard.setExitKey(key);
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Input Handling: Gamepad
    //----------------------------------------------------------------------------------

    /**
     * Detect if a gamepad is available
     *
     * @param gamepad Gamepad to query
     * @return {@code true} if gamepad number {@code number} is available
     */
    public boolean IsGamepadAvailable(int gamepad) {
        return (gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady();
    }

    /**
     * Return gamepad internal name id
     *
     * @param gamepad Gamepad to query
     * @return Internal name of the gamepad
     */
    public String GetGamepadName(int gamepad) {
        if (PLATFORM_DESKTOP) {
            if (input.gamepad[gamepad].getReady()) {
                return input.gamepad[gamepad].getName();
            }
            else {
                return null;
            }
        }
        else {
            return null;
        }
    }

    /**
     * Return gamepad axis count
     * @param gamepad
     * @return
     */
    public int GetGamepadAxisCount(int gamepad) {
        return input.gamepad[gamepad].getAxisCount();
    }

    /**
     * Return axis movement vector for a gamepad
     *
     * @param gamepad
     * @param axis
     * @return
     */
    public float GetGamepadAxisMovement(int gamepad, Gamepad.GamepadAxis axis) {
        return GetGamepadAxisMovement(gamepad, axis.GetValue());
    }

    /**
     * Return axis movement vector for a gamepad
     *
     * @param gamepad
     * @param axis
     * @return
     */
    public float GetGamepadAxisMovement(int gamepad, int axis) {
        float value = 0;

        if ((gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady() && (axis < MAX_GAMEPAD_AXIS) && (Math.abs(input.gamepad[gamepad].getAxisState()[axis]) > 0.1f)) {
            value = input.gamepad[gamepad].getAxisState()[axis];      // 0.1f = GAMEPAD_AXIS_MINIMUM_DRIFT/DELTA
        }

        return value;
    }

    /**
     * Detect if a gamepad button has been pressed once
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonPressed(int gamepad, Gamepad.GamepadButton button) {
        return IsGamepadButtonPressed(gamepad, button.GetValue());
    }

    /**
     * Detect if a gamepad button has been pressed once
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonPressed(int gamepad, int button) {
        return ((gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady() && (button < MAX_GAMEPAD_BUTTONS) &&
                (input.gamepad[gamepad].getPreviousButtonState()[button] == 0) && (input.gamepad[gamepad].getCurrentButtonState()[button] == 1));
    }

    /**
     * Detect if a gamepad button is being pressed
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonDown(int gamepad, Gamepad.GamepadButton button) {
        return IsGamepadButtonDown(gamepad, button.GetValue());
    }

    /**
     * Detect if a gamepad button is being pressed
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonDown(int gamepad, int button) {
        return ((gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady() && (button < MAX_GAMEPAD_BUTTONS) && (input.gamepad[gamepad].getCurrentButtonState()[button] == 1));
    }

    /**
     * Detect if a gamepad button has NOT been pressed once
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonReleased(int gamepad, Gamepad.GamepadButton button) {
        return IsGamepadButtonReleased(gamepad, button.GetValue());
    }

    /**
     * Detect if a gamepad button has NOT been pressed once
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonReleased(int gamepad, int button) {
        return ((gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady() && (button < MAX_GAMEPAD_BUTTONS) &&
                (input.gamepad[gamepad].getPreviousButtonState()[button] == 1) && (input.gamepad[gamepad].getCurrentButtonState()[button] == 0));
    }

    /**
     * Detect if a gamepad button is NOT being pressed
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonUp(int gamepad, Gamepad.GamepadButton button) {
        return IsGamepadButtonUp(gamepad, button.GetValue());
    }

    /**
     * Detect if a gamepad button is NOT being pressed
     * @param gamepad
     * @param button
     * @return
     */
    public boolean IsGamepadButtonUp(int gamepad, int button) {
        return ((gamepad < MAX_GAMEPADS) && input.gamepad[gamepad].getReady() && (button < MAX_GAMEPAD_BUTTONS) &&
                (input.gamepad[gamepad].getCurrentButtonState()[button] == 0));
    }

    /**
     * Get the last gamepad button pressed
     * @param gamepad Gamepad index to query
     * @return
     */
    public int GetGamepadButtonPressed(int gamepad) {
        return input.gamepad[gamepad].getLastButtonPressed();
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Input Handling: Mouse
    //----------------------------------------------------------------------------------

    /**
     * Set mouse cursor <br/>
     * NOTE: This is a no-op on platforms other than PLATFORM_DESKTOP
     *
     * @param cursor
     * @see Mouse.MouseCursor
     */
    public void SetMouseCursor(Mouse.MouseCursor cursor) {
        platform.SetMouseCursor(cursor);
    }

    /**
     * Set mouse position X and Y position
     * @param x Value to set the x coordinate to
     * @param y Value to set the y coordinate to
     */
    public void SetMousePosition(int x, int y) {
        platform.SetMousePosition(x, y);
    }

    /**
     * Detect if a mouse button has been pressed once
     *
     * @param button
     * @return
     * @see Mouse.MouseButton
     */
    public boolean IsMouseButtonPressed(Mouse.MouseButton button) {
        return IsMouseButtonPressed(button.GetValue());
    }

    /**
     * Detect if a mouse button has been pressed once
     *
     * @param button
     * @return
     */
    public boolean IsMouseButtonPressed(int button) {
        boolean pressed = (input.mouse.getCurrentButtonState()[button] == 1) &&
                (input.mouse.getPreviousButtonState()[button] == 0);

        /* TODO: Touch support - MODULE GESTURES
        // Map touches to mouse buttons checking
        if ((input.touch.currentTouchState[button] == 1) && (input.touch.previousTouchState[button] == 0)){
            pressed = true;
        }
        */

        return pressed;
    }

    /**
     * Detect if a mouse button is being pressed
     *
     * @param button
     * @return
     * @see Mouse.MouseButton
     */
    public boolean IsMouseButtonDown(Mouse.MouseButton button) {
        return IsMouseButtonDown(button.GetValue());
    }

    /**
     * Detect if a mouse button is being pressed
     *
     * @param button
     * @return
     */
    public boolean IsMouseButtonDown(int button) {
        boolean down = input.mouse.currentButtonState[button] == 1;

        // NOTE: Touches are considered like mouse buttons
        if (input.touch.currentTouchState[button]) {
            down = true;
        }

        return down;
    }

    /**
     * Detect if a mouse button has been released once
     *
     * @param button
     * @return
     * @see Mouse.MouseButton
     */
    public boolean IsMouseButtonReleased(Mouse.MouseButton button) {
        return IsMouseButtonReleased(button.GetValue());
    }

    /**
     * Detect if a mouse button has been released once
     *
     * @param button
     * @return
     */
    public boolean IsMouseButtonReleased(int button) {
        boolean released = (input.mouse.getCurrentButtonState()[button] == 0) && (input.mouse.getPreviousButtonState()[button] == 1);

        // Map touches to mouse buttons checking
        if ((!input.touch.currentTouchState[button]) && (input.touch.previousTouchState[button])) {
            released = true;
        }

        return released;
    }

    /**
     * Detect if a mouse button is NOT being pressed
     *
     * @param button
     * @return
     * @see Mouse.MouseButton
     */
    public boolean IsMouseButtonUp(Mouse.MouseButton button) {
        return !IsMouseButtonDown(button.GetValue());
    }

    /**
     * Detect if a mouse button is NOT being pressed
     *
     * @param button
     * @return
     */
    public boolean IsMouseButtonUp(int button) {
        return !IsMouseButtonDown(button);
    }

    /**
     * Returns mouse position X
     *
     * @return
     */
    public int GetMouseX() {
        return (int) ((input.mouse.currentPosition.x + input.mouse.offset.x) * input.mouse.scale.x);
    }

    /**
     * Returns mouse position Y
     *
     * @return
     */
    public int GetMouseY() {
        return (int) ((input.mouse.currentPosition.y + input.mouse.offset.y) * input.mouse.scale.y);
    }

    /**
     * Returns mouse position XY
     *
     * @return
     */
    public Vector2 GetMousePosition() {
        Vector2 position = new Vector2();

        position.x = ((input.mouse.currentPosition.x + input.mouse.offset.x) * input.mouse.scale.x);
        position.y = ((input.mouse.currentPosition.y + input.mouse.offset.y) * input.mouse.scale.y);

        return position;
    }

    /**
     * Get mouse delta between frames
     *
     * @return
     */
    public Vector2 GetMouseDelta() {
        Vector2 delta = new Vector2();

        delta.x = input.mouse.currentPosition.x - input.mouse.previousPosition.x;
        delta.y = input.mouse.currentPosition.y - input.mouse.previousPosition.y;

        return delta;
    }

    /**
     * Set mouse offset. This may be useful when rendering to different size targets.
     * @param offsetX
     * @param offsetY
     */
    public void SetMouseOffset(int offsetX, int offsetY) {
        input.mouse.setOffset(new Vector2((float) offsetX, (float) offsetY));
    }

    /**
     * Set mouse scaling. This may be useful when rendering to different size targets
     * @param scaleX
     * @param scaleY
     */
    public void SetMouseScale(float scaleX, float scaleY) {
        input.mouse.setScale(new Vector2(scaleX, scaleY));
    }

    /**
     * Returns mouse wheel movement Y
     *
     * @return
     */
    public float GetMouseWheelMove() {
        float result = 0.0f;

        if (Math.abs(input.mouse.currentWheelMove.x) > Math.abs(input.mouse.currentWheelMove.y)) {
            result = input.mouse.currentWheelMove.x;
        }
        else {
            result = input.mouse.currentWheelMove.y;
        }

        return result;
    }

    /**
     * Get mouse wheel movement X/Y as a vector
     *
     * @return
     */
    public Vector2 GetMouseWheelMoveV() {
        return input.mouse.currentWheelMove;
    }

    //----------------------------------------------------------------------------------
    // Module Functions Definition: Input Handling: Touch
    //----------------------------------------------------------------------------------

    /**
     * Returns touch position X for touch point 0 (relative to screen size)
     *
     * @return
     */
    public int GetTouchX() {
        int touchX = (int) input.touch.position[0].x;
        return touchX;
    }

    /**
     * Returns touch position Y for touch point 0 (relative to screen size)
     *
     * @return
     */
    public int GetTouchY() {
        int touchY = (int) input.touch.position[0].y;
        return touchY;
    }

    /**
     * Returns touch position XY for a touch point index (relative to screen size)
     *
     * @param index
     * @return
     */
    public Vector2 GetTouchPosition(int index) {
        Vector2 position = new Vector2(-1.0f, -1.0f);

        if (index < MAX_TOUCH_POINTS) {
            position = input.touch.position[index];
        }
        else {
            context.tracelog.TRACELOG(LOG_WARNING, "INPUT: Required touch point out of range (Max touch points: %d)", MAX_TOUCH_POINTS);
        }

        return position;
    }

    /**
     * Get touch point identifier for the given index
     *
     * @param index
     * @return
     */
    public int GetTouchPointId(int index) {
        int id = -1;

        if (index < MAX_TOUCH_POINTS) {
            id = input.touch.pointId[index];
        }

        return id;
    }

    /**
     * Get number of touch points
     *
     * @return
     */
    public int GetTouchPointCount() {
        return input.touch.pointCount;
    }

    //----------------------------------------------------------------------------------
    // Module internal Functions Definition
    //----------------------------------------------------------------------------------

    /**
     * Initialize hi-resolution timer
     */
    public void InitTimer() {
        time.setPrevious(GetTime());       // Get time as double
    }

    /**
     *
     * @param width Desired width of the viewport
     * @param height Desired height of the viewport
     */
    public void SetupViewport(int width, int height) {
        window.render.setWidth(width);
        window.render.setHeight(height);

        // Set viewport width and height
        // NOTE: We consider render size and offset in case black bars are required and
        // render area does not match full display area (this situation is only applicable on fullscreen mode)
        context.rlgl.rlViewport(
                (int) window.renderOffset.x / 2, (int) window.renderOffset.y / 2,
                (int) (window.render.width - window.renderOffset.x),
                (int) (window.render.height - window.renderOffset.y)
        );

        context.rlgl.rlMatrixMode(RL_PROJECTION);        // Switch to projection matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (projection)

        // Set orthographic projection to current framebuffer size
        // NOTE: Configured top-left corner as (0, 0)
        context.rlgl.rlOrtho(0, window.render.width, window.render.height, 0, 0.0f, 1.0f);

        context.rlgl.rlMatrixMode(RL_MODELVIEW);         // Switch back to modelview matrix
        context.rlgl.rlLoadIdentity();                   // Reset current matrix (modelview)
    }

    /**
     * Swap back buffer with front buffer (screen drawing)
     */
    public void SwapScreenBuffer() {
        platform.SwapScreenBuffer();
    }

    /**
     * Poll (store) all input events
     */
    public void PollInputEvents() {
        platform.PollInputEvents();
    }
    
    /**
     * Automation event recording </br>
     * Checking events in current frame and save them into currentEventList </br>
     * NOTE: Recording is by default done at EndDrawing(), before PollInputEvents() </br>
     */
    void RecordAutomationEvent() {
        if (currentEventList.count == currentEventList.capacity) return;

        // Keyboard input events recording
        //-------------------------------------------------------------------------------------
        for (int key = 0; key < MAX_KEYBOARD_KEYS; key++) {
            // Event type: INPUT_KEY_UP (only saved once)
            if (input.keyboard.previousKeyState[key] && !input.keyboard.currentKeyState[key]) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_KEY_UP.ordinal();
                currentEventList.events[currentEventList.count].params[0] = key;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_KEY_UP | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }

            // Event type: INPUT_KEY_DOWN
            if (input.keyboard.currentKeyState[key]) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_KEY_DOWN.ordinal();
                currentEventList.events[currentEventList.count].params[0] = key;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_KEY_DOWN | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }
        }
        //-------------------------------------------------------------------------------------

        // Mouse input currentEventList.events recording
        //-------------------------------------------------------------------------------------
        for (int button = 0; button < MAX_MOUSE_BUTTONS; button++) {
            // Event type: INPUT_MOUSE_BUTTON_UP
            if (input.mouse.previousButtonState[button] == 1 && input.mouse.currentButtonState[button] != 1) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_MOUSE_BUTTON_UP.ordinal();
                currentEventList.events[currentEventList.count].params[0] = button;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_MOUSE_BUTTON_UP | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }

            // Event type: INPUT_MOUSE_BUTTON_DOWN
            if (input.mouse.currentButtonState[button] == 1) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_MOUSE_BUTTON_DOWN.ordinal();
                currentEventList.events[currentEventList.count].params[0] = button;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_MOUSE_BUTTON_DOWN | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }
        }

        // Event type: INPUT_MOUSE_POSITION (only saved if changed)
        if (((int)input.mouse.currentPosition.x != (int)input.mouse.previousPosition.x) || ((int)input.mouse.currentPosition.y != (int)input.mouse.previousPosition.y)) {
            currentEventList.events[currentEventList.count].frame = time.frameCounter;
            currentEventList.events[currentEventList.count].type = INPUT_MOUSE_POSITION.ordinal();
            currentEventList.events[currentEventList.count].params[0] = (int)input.mouse.currentPosition.x;
            currentEventList.events[currentEventList.count].params[1] = (int)input.mouse.currentPosition.y;
            currentEventList.events[currentEventList.count].params[2] = 0;

            context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_MOUSE_POSITION | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
            currentEventList.count++;

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }
        }

        // Event type: INPUT_MOUSE_WHEEL_MOTION
        if (((int)input.mouse.currentWheelMove.x != (int)input.mouse.previousWheelMove.x) || ((int)input.mouse.currentWheelMove.y != (int)input.mouse.previousWheelMove.y)) {
            currentEventList.events[currentEventList.count].frame = time.frameCounter;
            currentEventList.events[currentEventList.count].type = INPUT_MOUSE_WHEEL_MOTION.ordinal();
            currentEventList.events[currentEventList.count].params[0] = (int)input.mouse.currentWheelMove.x;
            currentEventList.events[currentEventList.count].params[1] = (int)input.mouse.currentWheelMove.y;
            currentEventList.events[currentEventList.count].params[2] = 0;

            context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_MOUSE_WHEEL_MOTION | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
            currentEventList.count++;

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }
        }
        //-------------------------------------------------------------------------------------

        // Touch input currentEventList.events recording
        //-------------------------------------------------------------------------------------
        for (int id = 0; id < MAX_TOUCH_POINTS; id++) {
            // Event type: INPUT_TOUCH_UP
            if (input.touch.previousTouchState[id] && !input.touch.currentTouchState[id]) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_TOUCH_UP.ordinal();
                currentEventList.events[currentEventList.count].params[0] = id;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_TOUCH_UP | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }

            // Event type: INPUT_TOUCH_DOWN
            if (input.touch.currentTouchState[id]) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_TOUCH_DOWN.ordinal();
                currentEventList.events[currentEventList.count].params[0] = id;
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_TOUCH_DOWN | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }

            // Event type: INPUT_TOUCH_POSITION
            if (((int)input.touch.position[id].x != (int)input.touch.previousPosition[id].x) || ((int)input.touch.position[id].y != (int)input.touch.previousPosition[id].y)) {
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_TOUCH_POSITION.ordinal();
                currentEventList.events[currentEventList.count].params[0] = id;
                currentEventList.events[currentEventList.count].params[1] = (int)input.touch.position[id].x;
                currentEventList.events[currentEventList.count].params[2] = (int)input.touch.position[id].y;

                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_TOUCH_POSITION | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
            }

            if (currentEventList.count == currentEventList.capacity) {
                return;    // Security check
            }
        }
        //-------------------------------------------------------------------------------------

        // Gamepad input currentEventList.events recording
        //-------------------------------------------------------------------------------------
        for (int gamepad = 0; gamepad < MAX_GAMEPADS; gamepad++) {
            // Event type: INPUT_GAMEPAD_CONNECT
            /*
            if ((input.gamepad[gamepad].currentState[gamepad] != input.gamepad[gamepad].previousState[gamepad]) && (input.gamepad[gamepad].currentState[gamepad])) // Check if changed to ready
            {
                // TODO: Automation event: Save gamepad connect event
            }
            */
    
            // Event type: INPUT_GAMEPAD_DISCONNECT
            /*
            if ((input.gamepad[gamepad].currentState[gamepad] != input.gamepad[gamepad].previousState[gamepad]) && (!input.gamepad[gamepad].currentState[gamepad])) // Check if changed to not-ready
            {
                // TODO: Automation event: Save gamepad disconnect event
            }
            */

            for (int button = 0; button < MAX_GAMEPAD_BUTTONS; button++) {
                // Event type: INPUT_GAMEPAD_BUTTON_UP
                if (input.gamepad[gamepad].getPreviousButtonState()[button] != 1 && input.gamepad[gamepad].getCurrentButtonState()[button] != 1) {
                    currentEventList.events[currentEventList.count].frame = time.frameCounter;
                    currentEventList.events[currentEventList.count].type = INPUT_GAMEPAD_BUTTON_UP.ordinal();
                    currentEventList.events[currentEventList.count].params[0] = gamepad;
                    currentEventList.events[currentEventList.count].params[1] = button;
                    currentEventList.events[currentEventList.count].params[2] = 0;

                    context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_GAMEPAD_BUTTON_UP | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                    currentEventList.count++;
                }

                if (currentEventList.count == currentEventList.capacity) {
                    return;    // Security check
                }

                // Event type: INPUT_GAMEPAD_BUTTON_DOWN
                if (input.gamepad[gamepad].getCurrentButtonState()[button] == 1) {
                    currentEventList.events[currentEventList.count].frame = time.frameCounter;
                    currentEventList.events[currentEventList.count].type = INPUT_GAMEPAD_BUTTON_DOWN.ordinal();
                    currentEventList.events[currentEventList.count].params[0] = gamepad;
                    currentEventList.events[currentEventList.count].params[1] = button;
                    currentEventList.events[currentEventList.count].params[2] = 0;

                    context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_GAMEPAD_BUTTON_DOWN | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                    currentEventList.count++;
                }

                if (currentEventList.count == currentEventList.capacity) {
                    return;    // Security check
                }
            }

            for (int axis = 0; axis < MAX_GAMEPAD_AXIS; axis++) {
                // Event type: INPUT_GAMEPAD_AXIS_MOTION
                float defaultMovement = ((axis == GAMEPAD_AXIS_LEFT_TRIGGER.GetValue()) || (axis == GAMEPAD_AXIS_RIGHT_TRIGGER.GetValue()))? -1.0f : 0.0f;
                if (GetGamepadAxisMovement(gamepad, axis) != defaultMovement) {
                    currentEventList.events[currentEventList.count].frame = time.frameCounter;
                    currentEventList.events[currentEventList.count].type = INPUT_GAMEPAD_AXIS_MOTION.ordinal();
                    currentEventList.events[currentEventList.count].params[0] = gamepad;
                    currentEventList.events[currentEventList.count].params[1] = axis;
                    currentEventList.events[currentEventList.count].params[2] = (int)(input.gamepad[gamepad].getAxisState()[axis]*32768.0f);

                    context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_GAMEPAD_AXIS_MOTION | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                    currentEventList.count++;
                }

                if (currentEventList.count == currentEventList.capacity) {
                    return;    // Security check
                }
            }
        }
        //-------------------------------------------------------------------------------------

        if(SUPPORT_GESTURES_SYSTEM) {
            // Gestures input currentEventList.events recording
            //-------------------------------------------------------------------------------------
            if(context.gestures.gesturesData.current != GESTURE_NONE) {
                // Event type: INPUT_GESTURE
                currentEventList.events[currentEventList.count].frame = time.frameCounter;
                currentEventList.events[currentEventList.count].type = INPUT_GESTURE.ordinal();
                currentEventList.events[currentEventList.count].params[0] = context.gestures.gesturesData.current.getFlag();
                currentEventList.events[currentEventList.count].params[1] = 0;
                currentEventList.events[currentEventList.count].params[2] = 0;
        
                context.tracelog.TRACELOG(LOG_INFO, "AUTOMATION: Frame: %d | Event type: INPUT_GESTURE | Event parameters: %d, %d, %d", currentEventList.events[currentEventList.count].frame, currentEventList.events[currentEventList.count].params[0], currentEventList.events[currentEventList.count].params[1], currentEventList.events[currentEventList.count].params[2]);
                currentEventList.count++;
        
                if(currentEventList.count == currentEventList.capacity) {
                    return;    // Security check
                }
            }
            //-------------------------------------------------------------------------------------
        }
    }

}