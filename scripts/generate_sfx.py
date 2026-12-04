#!/usr/bin/env python3
"""
Deterministic 22050 Hz 16-bit mono PCM WAV synthesizer for Galaxy Swarm.
Honors 1981 Namco Galaga analog synth sweeps & 1993-1995 Amiga Deluxe Galaga / Paula audio:
- 24 SFX in app/src/main/assets/sfx/ peak-normalized to -0.7 dB.
- 4 BGM tracks in app/src/main/assets/music/ peak-normalized to -6.0 dB.
"""

from __future__ import annotations

import os
import wave
import numpy as np
from scipy import signal

SR = 22050
SFX_PEAK = 10.0 ** (-0.7 / 20.0)   # ~0.9226 (-0.7 dB)
BGM_PEAK = 10.0 ** (-6.0 / 20.0)   # ~0.5012 (-6.0 dB)

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SFX_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "sfx")
MUSIC_DIR = os.path.join(REPO_ROOT, "app", "src", "main", "assets", "music")


def t_axis(dur_sec: float) -> np.ndarray:
    n = int(round(dur_sec * SR))
    return np.arange(n, dtype=np.float64) / SR


def bandpass(x: np.ndarray, lo_hz: float, hi_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    lo = max(20.0, min(lo_hz, nyq - 150.0)) / nyq
    hi = max(lo + 0.005, min(hi_hz, nyq - 50.0) / nyq)
    sos = signal.butter(order, [lo, hi], btype="bandpass", output="sos")
    return signal.sosfilt(sos, x)


def lowpass(x: np.ndarray, cutoff_hz: float, order: int = 3) -> np.ndarray:
    nyq = 0.5 * SR
    c = max(20.0, min(cutoff_hz, nyq - 50.0)) / nyq
    sos = signal.butter(order, c, btype="lowpass", output="sos")
    return signal.sosfilt(sos, x)


def sine_sweep(f_start: float, f_end: float, dur_sec: float, exp_curve: bool = True) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = 2.0 * np.pi * np.cumsum(freq) / SR
    return np.sin(phase)


def pulse_wave(freq: float, dur_sec: float, duty: float = 0.25) -> np.ndarray:
    t = t_axis(dur_sec)
    phase = (t * freq) % 1.0
    return np.where(phase < duty, 1.0, -1.0)


def pulse_sweep(
    f_start: float,
    f_end: float,
    dur_sec: float,
    duty: float = 0.25,
    steps: int = 0,
    exp_curve: bool = True,
) -> np.ndarray:
    t = t_axis(dur_sec)
    u = t / max(dur_sec, 1e-6)
    if steps > 1:
        u = np.floor(u * steps) / float(steps - 1)
        u = np.clip(u, 0.0, 1.0)
    freq = f_start * ((f_end / f_start) ** u) if exp_curve else (f_start + (f_end - f_start) * u)
    phase = np.cumsum(freq / SR) % 1.0
    return np.where(phase < duty, 1.0, -1.0)


def saw_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    phase = (t * freq) % 1.0
    return 2.0 * phase - 1.0


def triangle_wave(freq: float, dur_sec: float) -> np.ndarray:
    t = t_axis(dur_sec)
    return 2.0 * np.abs(2.0 * ((t * freq) % 1.0) - 1.0) - 1.0


def chip_noise(dur_sec: float, step_div: int = 8, rng: np.random.Generator | None = None) -> np.ndarray:
    n = int(round(dur_sec * SR))
    if n <= 0:
        return np.zeros(0, dtype=np.float64)
    if rng is None:
        rng = np.random.default_rng(1981)
    div = max(1, int(step_div))
    m = (n + div - 1) // div
    raw = np.where(rng.random(m) >= 0.5, 1.0, -1.0)
    return np.repeat(raw, div)[:n]


def adsr_env(
    n: int,
    attack_s: float = 0.003,
    decay_s: float = 0.04,
    sustain: float = 0.5,
    release_s: float = 0.025,
) -> np.ndarray:
    env = np.ones(n, dtype=np.float64) * sustain
    a_n = min(n, max(1, int(round(attack_s * SR))))
    d_n = min(max(0, n - a_n), int(round(decay_s * SR)))
    r_n = min(n, max(1, int(round(release_s * SR))))
    env[:a_n] = np.linspace(0.0, 1.0, a_n)
    if d_n > 0:
        env[a_n : a_n + d_n] = np.linspace(1.0, sustain, d_n)
    env[-r_n:] *= np.linspace(1.0, 0.0, r_n)
    return env


def place(buf: np.ndarray, src: np.ndarray, start_sec: float, gain: float = 1.0) -> None:
    idx = int(round(start_sec * SR))
    if idx >= len(buf) or idx + len(src) <= 0:
        return
    src_start = max(0, -idx)
    dst_start = max(0, idx)
    count = min(len(src) - src_start, len(buf) - dst_start)
    if count > 0:
        buf[dst_start : dst_start + count] += gain * src[src_start : src_start + count]


def write_wav(path: str, samples: np.ndarray, target_peak: float) -> None:
    x = samples.astype(np.float64)
    x -= np.mean(x)
    fade = min(48, len(x) // 4)
    if fade > 1:
        x[:fade] *= np.linspace(0.0, 1.0, fade)
        x[-fade:] *= np.linspace(1.0, 0.0, fade)
    peak = float(np.max(np.abs(x)))
    if peak > 1e-9:
        x = x * (target_peak / peak)
    pcm = np.clip(np.round(x * 32767.0), -32768, 32767).astype(np.int16)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SR)
        wf.writeframes(pcm.tobytes())


def make_sfx(rng: np.random.Generator) -> dict[str, np.ndarray]:
    out: dict[str, np.ndarray] = {}

    # 1. laser_shot - crisp Galaga-style twin pulse sweep
    t = t_axis(0.115)
    out["laser_shot"] = lowpass(pulse_sweep(1680.0, 340.0, 0.115, duty=0.25), 5400.0) * np.exp(-t / 0.036)

    # 2. plasma_shot - heavy sci-fi plasma core burst
    t = t_axis(0.16)
    p = 0.65 * lowpass(saw_wave(310.0, 0.16), 2400.0) + 0.55 * sine_sweep(980.0, 190.0, 0.16)
    out["plasma_shot"] = p * np.exp(-t / 0.055) * adsr_env(len(t), 0.002, 0.03, 0.7, 0.03)

    # 3. enemy_dive_warble - fluttering arcade dive trill
    t = t_axis(0.32)
    warble_hz = 640.0 * (0.72 + 0.28 * np.sin(2.0 * np.pi * 19.0 * t)) * np.exp(-t * 1.1)
    ph = np.cumsum(warble_hz / SR) % 1.0
    out["enemy_dive_warble"] = lowpass(np.where(ph < 0.3, 1.0, -1.0), 3400.0) * adsr_env(len(t), 0.01, 0.05, 0.75, 0.07)

    # 4. enemy_hit - punchy metallic crunch
    t = t_axis(0.10)
    out["enemy_hit"] = bandpass(chip_noise(0.10, 6, rng), 500.0, 4200.0) * np.exp(-t / 0.032)

    # 5. commander_armor_hit - sharp metallic ricochet ping
    t = t_axis(0.16)
    ping = 0.6 * pulse_wave(1480.0, 0.16, 0.25) + 0.4 * sine_sweep(2100.0, 1180.0, 0.16)
    out["commander_armor_hit"] = lowpass(ping, 5800.0) * np.exp(-t / 0.048)

    # 6. explosion_small - crisp arcade enemy pop
    t = t_axis(0.22)
    boom = lowpass(pulse_sweep(240.0, 58.0, 0.18, 0.5, steps=8), 1600.0) * np.exp(-t_axis(0.18) / 0.05)
    nz = bandpass(chip_noise(0.22, 8, rng), 320.0, 3600.0) * np.exp(-t / 0.065)
    buf = np.zeros_like(t)
    place(buf, nz, 0.0, 0.85)
    place(buf, boom, 0.0, 0.75)
    out["explosion_small"] = buf

    # 7. explosion_large - deep Amiga blast
    t = t_axis(0.42)
    boom_l = lowpass(sine_sweep(180.0, 38.0, 0.36), 900.0) * np.exp(-t_axis(0.36) / 0.12)
    nz_l = bandpass(chip_noise(0.42, 10, rng), 200.0, 2800.0) * np.exp(-t / 0.13)
    buf = np.zeros_like(t)
    place(buf, nz_l, 0.0, 0.90)
    place(buf, boom_l, 0.0, 0.90)
    out["explosion_large"] = buf

    # 8. boss_explode - multi-stage mothership detonation
    t = t_axis(0.95)
    buf = np.zeros_like(t)
    for idx, off in enumerate([0.0, 0.16, 0.34, 0.52]):
        dur = 0.34 if idx < 3 else 0.42
        seg = bandpass(chip_noise(dur, 10 - idx, rng), 180.0, 3200.0) * np.exp(-t_axis(dur) / (0.10 + idx * 0.02))
        sub = lowpass(sine_sweep(150.0, 34.0, dur), 800.0) * np.exp(-t_axis(dur) / 0.12)
        place(buf, seg + 0.8 * sub, off, 0.75 + idx * 0.08)
    out["boss_explode"] = buf

    # 9. tractor_beam_loop - rising harmonic beam warble (seamless ~0.64s cycle)
    dur_tb = 0.64
    t_tb = t_axis(dur_tb)
    f_tb = 280.0 + 180.0 * (0.5 - 0.5 * np.cos(2.0 * np.pi * t_tb / dur_tb))
    vib = 1.0 + 0.08 * np.sin(2.0 * np.pi * 14.0 * t_tb)
    ph_tb = np.cumsum((f_tb * vib) / SR)
    beam = 0.6 * np.sin(2.0 * np.pi * ph_tb) + 0.4 * np.sin(4.0 * np.pi * ph_tb)
    out["tractor_beam_loop"] = lowpass(beam, 3200.0)

    # 10. ship_captured - urgent alarm descend
    buf = np.zeros(int(0.56 * SR), dtype=np.float64)
    for idx, hz in enumerate([920.0, 740.0, 620.0, 480.0, 360.0]):
        n = lowpass(pulse_wave(hz, 0.10, 0.35), 4200.0) * adsr_env(int(round(0.10 * SR)), 0.005, 0.02, 0.7, 0.02)
        place(buf, n, idx * 0.105, 0.88)
    out["ship_captured"] = buf

    # 11. ship_rescued_fanfare - joyful Dual Fighter rescue & dock jingle
    buf = np.zeros(int(0.68 * SR), dtype=np.float64)
    notes = [(523.25, 0.0, 0.11), (659.25, 0.10, 0.11), (783.99, 0.20, 0.11), (1046.50, 0.30, 0.34)]
    for hz, st, dr in notes:
        w = (0.7 * pulse_wave(hz, dr, 0.25) + 0.3 * triangle_wave(hz * 2.0, dr))
        w = lowpass(w, 5600.0) * adsr_env(int(round(dr * SR)), 0.004, 0.03, 0.75, 0.05)
        place(buf, w, st, 0.85)
    out["ship_rescued_fanfare"] = buf

    # 12. challenge_start - upbeat fanfare
    buf = np.zeros(int(0.58 * SR), dtype=np.float64)
    for idx, hz in enumerate([440.0, 554.37, 659.25, 880.0]):
        dr = 0.11 if idx < 3 else 0.24
        w = lowpass(pulse_wave(hz, dr, 0.25), 5400.0) * adsr_env(int(round(dr * SR)), 0.003, 0.025, 0.7, 0.04)
        place(buf, w, idx * 0.11, 0.88)
    out["challenge_start"] = buf

    # 13. challenge_perfect - 40/40 Perfect Clear triumph chord
    buf = np.zeros(int(0.84 * SR), dtype=np.float64)
    for idx, hz in enumerate([523.25, 659.25, 783.99, 1046.50, 1318.51, 1567.98]):
        dr = 0.12 if idx < 5 else 0.35
        w = lowpass(0.7 * pulse_wave(hz, dr, 0.25) + 0.3 * saw_wave(hz, dr), 5800.0) * adsr_env(int(round(dr * SR)), 0.004, 0.03, 0.7, 0.06)
        place(buf, w, idx * 0.085, 0.82)
    out["challenge_perfect"] = buf

    # 14. meteor_crack - stony asteroid crunch
    t = t_axis(0.16)
    out["meteor_crack"] = bandpass(chip_noise(0.16, 12, rng), 240.0, 2600.0) * np.exp(-t / 0.048)

    # 15. credit_pickup - bright coin chime (B5 -> E6)
    buf = np.zeros(int(0.24 * SR), dtype=np.float64)
    c1 = lowpass(pulse_wave(987.77, 0.06, 0.25), 5400.0) * np.exp(-t_axis(0.06) / 0.025)
    c2 = lowpass(pulse_wave(1318.51, 0.16, 0.25), 6000.0) * np.exp(-t_axis(0.16) / 0.05)
    place(buf, c1, 0.0, 0.85)
    place(buf, c2, 0.055, 0.95)
    out["credit_pickup"] = buf

    # 16. extra_letter - ascending synth chime
    buf = np.zeros(int(0.30 * SR), dtype=np.float64)
    for idx, hz in enumerate([659.25, 880.0, 1174.66]):
        w = lowpass(pulse_wave(hz, 0.09, 0.25), 5800.0) * np.exp(-t_axis(0.09) / 0.035)
        place(buf, w, idx * 0.065, 0.86)
    out["extra_letter"] = buf

    # 17. powerup_pickup - shimmering boost chord
    buf = np.zeros(int(0.36 * SR), dtype=np.float64)
    for idx, hz in enumerate([523.25, 783.99, 1046.50, 1567.98]):
        w = lowpass(0.6 * pulse_wave(hz, 0.12, 0.25) + 0.4 * triangle_wave(hz, 0.12), 5600.0) * np.exp(-t_axis(0.12) / 0.045)
        place(buf, w, idx * 0.055, 0.85)
    out["powerup_pickup"] = buf

    # 18. skull_warning - low mischievous buzz
    t = t_axis(0.28)
    step_hz = np.where((np.floor(t / 0.045).astype(int) % 2) == 0, 195.0, 145.0)
    ph = np.cumsum(step_hz / SR) % 1.0
    out["skull_warning"] = lowpass(2.0 * ph - 1.0, 2200.0) * adsr_env(len(t), 0.005, 0.04, 0.75, 0.05)

    # 19. skull_shatter - crystal shatter jackpot
    buf = np.zeros(int(0.34 * SR), dtype=np.float64)
    shatter = bandpass(chip_noise(0.15, 3, rng), 1800.0, 7500.0) * np.exp(-t_axis(0.15) / 0.04)
    place(buf, shatter, 0.0, 0.80)
    for idx, hz in enumerate([1318.51, 1567.98, 2093.0]):
        w = lowpass(pulse_wave(hz, 0.10, 0.25), 6200.0) * np.exp(-t_axis(0.10) / 0.035)
        place(buf, w, 0.05 + idx * 0.055, 0.88)
    out["skull_shatter"] = buf

    # 20. nova_bomb - massive EMP bass sweep
    t = t_axis(0.58)
    emp = lowpass(sine_sweep(680.0, 42.0, 0.58), 2200.0) * np.exp(-t / 0.19)
    crack = bandpass(chip_noise(0.35, 6, rng), 400.0, 5200.0) * np.exp(-t_axis(0.35) / 0.09)
    buf = np.zeros_like(t)
    place(buf, emp, 0.0, 0.95)
    place(buf, crack, 0.0, 0.70)
    out["nova_bomb"] = buf

    # 21. shop_buy - tactile register confirm chime
    buf = np.zeros(int(0.26 * SR), dtype=np.float64)
    b1 = lowpass(pulse_wave(880.0, 0.07, 0.25), 5200.0) * np.exp(-t_axis(0.07) / 0.025)
    b2 = lowpass(pulse_wave(1318.51, 0.16, 0.25), 5800.0) * np.exp(-t_axis(0.16) / 0.05)
    place(buf, b1, 0.0, 0.85)
    place(buf, b2, 0.06, 0.95)
    out["shop_buy"] = buf

    # 22. extra_life - classic 1-UP arpeggio
    buf = np.zeros(int(0.55 * SR), dtype=np.float64)
    for idx, hz in enumerate([329.63, 392.00, 659.25, 523.25, 587.33, 783.99]):
        w = lowpass(pulse_wave(hz, 0.09, 0.25), 5600.0) * adsr_env(int(round(0.09 * SR)), 0.002, 0.02, 0.65, 0.025)
        place(buf, w, idx * 0.075, 0.88)
    out["extra_life"] = buf

    # 23. player_die - dramatic retro explosion
    t = t_axis(0.62)
    sub = lowpass(sine_sweep(220.0, 36.0, 0.56), 950.0) * np.exp(-t_axis(0.56) / 0.17)
    nz = bandpass(chip_noise(0.62, 10, rng), 180.0, 3000.0) * np.exp(-t / 0.18)
    buf = np.zeros_like(t)
    place(buf, nz, 0.0, 0.92)
    place(buf, sub, 0.0, 0.92)
    out["player_die"] = buf

    # 24. ui_click - crisp interface tap
    t = t_axis(0.048)
    out["ui_click"] = lowpass(pulse_sweep(1100.0, 720.0, 0.048, 0.25), 5200.0) * np.exp(-t / 0.015)

    return out


def make_loop_track(
    step_sec: float,
    lead_notes: list[float | None],
    bass_notes: list[float | None],
    arp_notes: list[float | None],
    lead_duty: float = 0.25,
) -> np.ndarray:
    steps = len(lead_notes)
    total_dur = steps * step_sec
    buf = np.zeros(int(round(total_dur * SR)), dtype=np.float64)
    for i in range(steps):
        st = i * step_sec
        ln = lead_notes[i]
        if ln is not None:
            dr = step_sec * 0.88
            w = lowpass(0.72 * pulse_wave(ln, dr, lead_duty) + 0.28 * saw_wave(ln, dr), 4800.0)
            w *= adsr_env(int(round(dr * SR)), 0.004, 0.03, 0.62, 0.03)
            place(buf, w, st, 0.55)
        bn = bass_notes[i % len(bass_notes)]
        if bn is not None:
            dr = step_sec * 0.90
            w = lowpass(0.65 * triangle_wave(bn, dr) + 0.35 * pulse_wave(bn, dr, 0.5), 1400.0)
            w *= adsr_env(int(round(dr * SR)), 0.004, 0.04, 0.72, 0.025)
            place(buf, w, st, 0.62)
        an = arp_notes[i % len(arp_notes)]
        if an is not None:
            dr = step_sec * 0.72
            w = lowpass(pulse_wave(an, dr, 0.18), 4200.0) * adsr_env(int(round(dr * SR)), 0.003, 0.02, 0.45, 0.02)
            place(buf, w, st, 0.30)
    return buf


def make_music() -> dict[str, np.ndarray]:
    # Note frequencies
    A2, C3, D3, E3, F3, G3, A3, B3 = 110.0, 130.81, 146.83, 164.81, 174.61, 196.00, 220.00, 246.94
    C4, D4, E4, F4, G4, Gs4, A4, B4 = 261.63, 293.66, 329.63, 349.23, 392.00, 415.30, 440.00, 493.88
    C5, D5, E5, F5, G5, A5 = 523.25, 587.33, 659.25, 698.46, 783.99, 880.00

    # 1. title_theme - heroic 16-bit synth-space anthem (32 steps @ 0.16s = 5.12s seamless loop)
    title_lead = [
        A4, None, C5, E5, A5, None, G5, E5,
        F5, None, E5, D5, E5, None, C5, None,
        D5, None, F5, A5, G5, None, E5, C5,
        B4, C5, D5, E5, Gs4, B4, E5, None,
    ]
    title_bass = [
        A2, A2, A3, A2, A2, A2, A3, A2,
        F3, F3, F3, F3, C3, C3, C3, C3,
        D3, D3, D3, D3, C3, C3, C3, C3,
        E3, E3, E3, E3, E3, E3, E3, E3,
    ]
    title_arp = [C4, E4, A4, E4] * 8

    # 2. wave_theme - driving energetic cosmic arcade bassline + arpeggio loop (32 steps @ 0.135s)
    wave_lead = [
        E4, G4, B4, E5, D5, B4, G4, None,
        C5, B4, A4, G4, A4, None, E4, None,
        F4, A4, C5, F5, E5, C5, A4, None,
        B4, G4, E4, B4, E5, None, D5, B4,
    ]
    wave_bass = [
        E3, E3, E3, E3, E3, E3, G3, A3,
        A2, A2, A2, A2, A2, A2, C3, D3,
        F3, F3, F3, F3, F3, F3, A3, G3,
        E3, E3, B3, E3, E3, E3, B3, E3,
    ]
    wave_arp = [E4, B4, E5, B4] * 8

    # 3. boss_theme - urgent high-tempo mothership battle theme (32 steps @ 0.115s)
    boss_lead = [
        D5, None, D5, F5, E5, D5, Cs5 := 554.37, A4,
        D5, None, F5, A5, G5, F5, E5, None,
        Bb4 := 466.16, D5, F5, Bb4, A4, C5, E5, A4,
        G4, Bb4, D5, G4, A4, Cs5, E5, A5,
    ]
    boss_bass = [
        D3, D3, D3, D3, A2, A2, A2, A2,
        D3, D3, D3, D3, A2, A2, A2, A2,
        G3, G3, G3, G3, F3, F3, F3, F3,
        G3, G3, G3, G3, A3, A3, A3, A3,
    ]
    boss_arp = [D4, F4, A4, F4] * 8

    # 4. shop_theme - upbeat funky Amiga Space-Shop groove (32 steps @ 0.15s)
    shop_lead = [
        C5, None, E5, G5, None, E5, D5, C5,
        A4, C5, E5, None, G5, None, E5, None,
        F4, A4, C5, F5, None, E5, D5, C5,
        G4, B4, D5, G5, None, F5, D5, B4,
    ]
    shop_bass = [
        C3, None, C3, G3, C3, None, E3, G3,
        A2, None, A2, E3, A2, None, C3, E3,
        F3, None, F3, C4 := 261.63, F3, None, A3, C3,
        G3, None, G3, D3, G3, None, B3, D3,
    ]
    shop_arp = [E4, G4, C5, G4] * 8

    return {
        "title_theme": make_loop_track(0.16, title_lead, title_bass, title_arp, lead_duty=0.25),
        "wave_theme": make_loop_track(0.135, wave_lead, wave_bass, wave_arp, lead_duty=0.30),
        "boss_theme": make_loop_track(0.115, boss_lead, boss_bass, boss_arp, lead_duty=0.35),
        "shop_theme": make_loop_track(0.15, shop_lead, shop_bass, shop_arp, lead_duty=0.22),
    }


def main() -> None:
    rng = np.random.default_rng(1981_1995)
    sfx_map = make_sfx(rng)
    for name, samples in sfx_map.items():
        path = os.path.join(SFX_DIR, f"{name}.wav")
        write_wav(path, samples, SFX_PEAK)
        print(f"Wrote SFX: {name}.wav ({len(samples)} samples)")

    music_map = make_music()
    for name, samples in music_map.items():
        path = os.path.join(MUSIC_DIR, f"{name}.wav")
        write_wav(path, samples, BGM_PEAK)
        print(f"Wrote Music: {name}.wav ({len(samples)} samples)")


if __name__ == "__main__":
    main()
