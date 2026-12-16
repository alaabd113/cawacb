"""Run from repo root on Linux with Mesa EGL/GLES. No Android SDK required."""
import ctypes as c
import math
import os
from pathlib import Path
import re

os.environ.setdefault("EGL_PLATFORM", "surfaceless")
egl = c.CDLL("libEGL.so.1")
gl = c.CDLL("libGLESv2.so.2")
P, I, F = c.c_void_p, c.c_int, c.c_float
WIDTH, HEIGHT = 401, 201
ROOT = Path("app/src/main/java/com/example/engine")


def egl_init():
    egl.eglGetDisplay.restype = P
    display = P(egl.eglGetDisplay(0))
    assert egl.eglInitialize(display, None, None)
    config, total = P(), I()
    attrs = (I * 11)(0x3033, 1, 0x3040, 64, 0x3024, 8, 0x3023, 8, 0x3022, 8, 0x3038)
    assert egl.eglChooseConfig(display, attrs, c.byref(config), 1, c.byref(total)) and total.value
    egl.eglCreateContext.restype = egl.eglCreatePbufferSurface.restype = P
    ctx = P(egl.eglCreateContext(display, config, None, (I * 3)(0x3098, 3, 0x3038)))
    size = (I * 5)(0x3057, WIDTH, 0x3056, HEIGHT, 0x3038)
    surface = P(egl.eglCreatePbufferSurface(display, config, size))
    assert ctx and surface and egl.eglMakeCurrent(display, surface, surface, ctx)
    gl.glGetString.restype = c.c_char_p
    print(gl.glGetString(0x1F01), gl.glGetString(0x1F02))


def check(handle, kind, name, flag):
    ok = I()
    getattr(gl, f"glGet{kind}iv")(handle, flag, c.byref(ok))
    if not ok.value:
        log = c.create_string_buffer(4096)
        getattr(gl, f"glGet{kind}InfoLog")(handle, len(log), None, log)
        raise RuntimeError(f"{name} — {log.value.decode()}")


def programs():
    sources = {}
    for file in ["ShaderPrograms", "VortexAndSkyShaders"]:
        code = (ROOT / (file + ".kt")).read_text()
        for name, src in re.findall(r'const val (\w+) = """(.*?)"""', code, re.S):
            sources[name] = re.sub(r'\$NOISE(?:_GLSL)?', lambda _: sources["NOISE_GLSL"], src)
    renderer = (ROOT / "CosmosGlRenderer.kt").read_text()
    pairs = re.findall(r'GlUtils.compileProgram\(\w+\.(\w+), \w+\.(\w+)\)', renderer)
    assert len(pairs) == renderer.count("GlUtils.compileProgram(")
    results = {}
    for vertex, fragment in pairs:
        program = gl.glCreateProgram()
        for name, stage in [(vertex, 0x8B31), (fragment, 0x8B30)]:
            shader = gl.glCreateShader(stage)
            src = c.c_char_p(sources[name].encode())
            gl.glShaderSource(shader, 1, c.byref(src), None)
            gl.glCompileShader(shader)
            check(shader, "Shader", name, 0x8B81)
            gl.glAttachShader(program, shader)
            gl.glDeleteShader(shader)
        gl.glLinkProgram(program)
        check(program, "Program", vertex + " + " + fragment, 0x8B82)
        results[vertex] = program
        results[fragment] = program
    print(f"Linked {len(pairs)} GLES programs")
    return results


def render(program, spin, steps, disk=0, radius=14.0, latitude=0.0):
    gl.glUseProgram(program)
    buf = I()
    gl.glGenBuffers(1, c.byref(buf))
    gl.glBindBuffer(0x8892, buf)
    vertices = (F * 6)(-1, -1, 3, -1, -1, 3)
    gl.glBufferData(0x8892, c.sizeof(vertices), vertices, 0x88E4)
    gl.glEnableVertexAttribArray(0)
    gl.glVertexAttribPointer(0, 2, 0x1406, 0, 0, None)
    sn, cs = math.sin(latitude), math.cos(latitude)
    values = dict(uCamPos=(0, radius*sn, radius*cs), uCamFwd=(0, -sn, -cs),
                  uCamRight=(1, 0, 0), uCamUp=(0, cs, -sn),
                  uSpin=spin, uEv=0.5*(1+math.sqrt(1-spin**2)),
                  uIsco=1.16044 if spin else 3, uAccretion=disk, uDoppler=1,
                  uLensing=1, uTanFov=math.tan(math.radians(26)),
                  uAspect=WIDTH/HEIGHT, uHdrScale=1 if disk else 10000)
    for name, value in values.items():
        loc = gl.glGetUniformLocation(program, name.encode())
        if isinstance(value, tuple):
            gl.glUniform3f(loc, *map(F, value))
        else:
            gl.glUniform1f(loc, F(value))
    gl.glUniform1i(gl.glGetUniformLocation(program, b"uMaxSteps"), steps)
    gl.glDrawArrays(4, 0, 3)
    pixels = (c.c_ubyte * (WIDTH*HEIGHT*4))()
    gl.glReadPixels(0, 0, WIDTH, HEIGHT, 0x1908, 0x1401, pixels)
    gl.glDeleteBuffers(1, c.byref(buf))
    assert gl.glGetError() == 0
    return bytes(pixels)



def check_sky_occlusion(program):
    """A star above the horizon shines unless the lunar disk lies in front of it."""
    gl.glUseProgram(program)
    loc = lambda name: gl.glGetUniformLocation(program, name.encode())
    identity = (F * 16)(1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1)
    for name in ("uMvp", "uToHorizon"):
        gl.glUniformMatrix4fv(loc(name), 1, 0, identity)
    for name in ("uVisibility", "uPixelRatio", "uHdrScale"):
        gl.glUniform1f(loc(name), F(1))
    for i in range(4):
        gl.glDisableVertexAttribArray(i)
    gl.glVertexAttrib3f(1, F(1), F(1), F(1))
    gl.glVertexAttrib1f(2, F(8))

    def visible(y, moon):
        gl.glClear(0x4000)
        gl.glUniform3f(loc("uOccultingMoon"), *map(F, moon))
        gl.glVertexAttrib3f(0, F(0), F(y), F(0))
        gl.glDrawArrays(0, 0, 1)
        pixels = (c.c_ubyte * (WIDTH*HEIGHT*4))()
        gl.glReadPixels(0, 0, WIDTH, HEIGHT, 0x1908, 0x1401, pixels)
        assert gl.glGetError() == 0
        return max(pixels[0::4]) > 50

    assert visible(0.5, (1, 0, 0))
    assert not visible(0.5, (0, 1, 0))
    assert not visible(-0.5, (1, 0, 0))
    assert visible(-0.5, (0, 0, 0))  # Space view has no ground plane.
    print("Sky horizon and lunar occultation checks passed")


if __name__ == "__main__":
    egl_init()
    pairs = programs()
    bh = pairs["BLACK_HOLE_FS"]
    # Schwarzschild critical impact parameter is 3 sqrt(3) M.
    for radius, latitude in [(14.0, 0.0), (22.0, 0.15), (42.0, 1.3)]:
        angle = math.asin(1.5 * math.sqrt(3) * math.sqrt(1 - 1/radius) / radius)
        expected = 0.5 * HEIGHT * math.tan(angle) / math.tan(math.radians(26))
        for steps in (46, 68, 108):
            frame = render(bh, 0.0, steps, radius=radius, latitude=latitude)
            center = ((HEIGHT//2)*WIDTH + WIDTH//2)*4
            def lit(i):
                return any(frame[center+4*i:center+4*i+3])
            edges = [next(i for i in range(100) if lit(sign*i)) for sign in (-1, 1)]
            print(f"steps={steps} radius={radius} shadow radii {edges}, reference {expected:.2f}")
            assert all(abs(x - expected) < 2 for x in edges)
            if radius == 14:
                frame = render(bh, 0.9, steps)
                asymmetric = [next(i for i in range(100) if lit(sign*i)) for sign in (-1, 1)]
                assert asymmetric[1] - asymmetric[0] > 10
    disk = render(bh, 0.9, 108, 1.32, latitude=0.19)
    assert sum(v > 80 for v in disk[0::4]) > 500
    check_sky_occlusion(pairs["STARS_VS"])
