#!/usr/bin/env python3
"""
Processes strictly halal CC0 tactile Foley recordings from tools/cc0_audio_cache/
into mobile-optimized Android raw resources in app/src/main/res/raw/.

STRICT HALAL GUARDRAIL:
- Zero musical instruments, zero bells, zero chimes, zero pitched melodic tones.
- Only physical wood/stone/ceramic clicks, soft cloth/step Foley, gentle water trickle,
  and calm desert breeze.
"""

import os
import subprocess
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CACHE = os.path.join(ROOT, "tools", "cc0_audio_cache")
OUT = os.path.join(ROOT, "app", "src", "main", "res", "raw")
os.makedirs(OUT, exist_ok=True)

FFMPEG = "/opt/homebrew/bin/ffmpeg"


def run_ffmpeg(args):
    cmd = [FFMPEG, "-y", "-hide_banner", "-loglevel", "error"] + args
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"ffmpeg failed: {' '.join(cmd)}\n{res.stderr}")


def build_single_foley(src_name, dst_name, af_filter, duration_s=None):
    src = os.path.join(CACHE, src_name)
    dst = os.path.join(OUT, dst_name)
    args = ["-i", src]
    if duration_s is not None:
        args += ["-t", f"{duration_s:.3f}"]
    args += ["-ac", "1", "-ar", "44100", "-af", af_filter, "-sample_fmt", "s16", dst]
    run_ffmpeg(args)
    print(f"  [OK] {dst_name} <- {src_name} ({os.path.getsize(dst):,} bytes)")


def build_double_detent(src_name, dst_name):
    """Creates a warm non-musical double wooden/stone master-bead clack for 33/66/100 milestones."""
    src = os.path.join(CACHE, src_name)
    dst = os.path.join(OUT, dst_name)
    fc = (
        "[0:a]atrim=0:0.14,lowpass=f=2400,highpass=f=180,volume=0.85,asplit=2[a1][a2];"
        "[a2]adelay=115|115,asetrate=44100*0.92,aresample=44100,volume=0.95[a2d];"
        "[a1][a2d]amix=inputs=2:duration=longest:normalize=0,"
        "afade=t=out:st=0.22:d=0.08,alimiter=limit=0.90[out]"
    )
    run_ffmpeg([
        "-i", src,
        "-filter_complex", fc,
        "-map", "[out]",
        "-ac", "1", "-ar", "44100", "-sample_fmt", "s16",
        dst,
    ])
    print(f"  [OK] {dst_name} (double imame bead detent, {os.path.getsize(dst):,} bytes)")


def build_seamless_loop(src_name, dst_name, start_s, loop_len_s, xfade_s, af_filter):
    """Extracts a serene, seamlessly crossfaded OGG Vorbis ambience loop."""
    src = os.path.join(CACHE, src_name)
    dst = os.path.join(OUT, dst_name)
    # Take [start .. start+loop_len] and crossfade tail with head for seamless looping
    seg_a_end = start_s + loop_len_s
    seg_b_start = seg_a_end
    seg_b_end = seg_b_start + xfade_s
    fc = (
        f"[0:a]aformat=channel_layouts=mono:sample_rates=44100,{af_filter},asplit=2[s1][s2];"
        f"[s1]atrim=start={start_s}:end={seg_a_end},asetpts=PTS-STARTPTS[main];"
        f"[s2]atrim=start={seg_b_start}:end={seg_b_end},asetpts=PTS-STARTPTS,"
        f"afade=t=out:st=0:d={xfade_s}[tail];"
        f"[main]afade=t=in:st=0:d={xfade_s}[mainf];"
        f"[mainf][tail]amix=inputs=2:duration=first:normalize=0,volume=0.75[out]"
    )
    run_ffmpeg([
        "-i", src,
        "-filter_complex", fc,
        "-map", "[out]",
        "-ac", "1", "-ar", "22050", "-sample_fmt", "s16",
        dst,
    ])
    print(f"  [OK] {dst_name} (seamless {loop_len_s}s loop, {os.path.getsize(dst):,} bytes)")


def main():
    print("Preparing strictly halal CC0 tactile Foley audio into app/src/main/res/raw/...")

    # 1. Five material-matched dull tasbih bead clicks (100% physical percussion Foley, zero pitch rings)
    build_single_foley(
        "chipsCollide1.ogg",
        "bead_click_jade.wav",
        "lowpass=f=3200,highpass=f=220,asetrate=44100*0.92,aresample=44100,afade=t=out:st=0.06:d=0.05,volume=0.88",
        duration_s=0.12,
    )
    build_single_foley(
        "impactWood_light_000.ogg",
        "bead_click_wood.wav",
        "lowpass=f=2100,highpass=f=150,asetrate=44100*1.12,aresample=44100,afade=t=out:st=0.07:d=0.05,volume=0.95",
        duration_s=0.13,
    )
    build_single_foley(
        "impactPlate_light_001.ogg",
        "bead_click_obsidian.wav",
        "lowpass=f=1900,highpass=f=140,asetrate=44100*0.78,aresample=44100,afade=t=out:st=0.07:d=0.05,volume=0.92",
        duration_s=0.13,
    )
    build_single_foley(
        "chipsCollide2.ogg",
        "bead_click_pearl.wav",
        "lowpass=f=3800,highpass=f=300,asetrate=44100*1.08,aresample=44100,afade=t=out:st=0.055:d=0.045,volume=0.84",
        duration_s=0.11,
    )
    build_single_foley(
        "dieGrab1.ogg",
        "bead_click_amber.wav",
        "lowpass=f=2600,highpass=f=190,asetrate=44100*0.98,aresample=44100,afade=t=out:st=0.065:d=0.05,volume=0.90",
        duration_s=0.12,
    )

    # 2. Soft cushioned cloth & gentle footstep leap pop
    build_single_foley(
        "cloth2.ogg",
        "jump_soft_cloth.wav",
        "lowpass=f=1800,highpass=f=120,afade=t=in:st=0:d=0.015,afade=t=out:st=0.13:d=0.08,volume=0.72",
        duration_s=0.22,
    )

    # 3. Medallion pass soft air/silk breath whoosh (zero bell/chime!)
    build_single_foley(
        "cardSlide2.ogg",
        "medallion_breath_shimmer.wav",
        "bandpass=f=1400:width_type=h:w=1600,asetrate=44100*0.85,aresample=44100,afade=t=in:st=0:d=0.03,afade=t=out:st=0.15:d=0.12,volume=0.62",
        duration_s=0.28,
    )

    # 4. Milestone 33/66/100 double master-bead (imame) wooden detent (zero musical chime!)
    build_double_detent("impactWood_medium_000.ogg", "milestone_double_detent.wav")

    # 5. Serene Courtyard Water & Desert Fajr Breeze seamless loops (22.05kHz mono WAV = gapless loop)
    build_seamless_loop(
        "fountain_in_toulouse.ogg",
        "ambience_courtyard_water.wav",
        start_s=1.0,
        loop_len_s=8.0,
        xfade_s=1.2,
        af_filter="lowpass=f=2600,highpass=f=180,volume=0.42",
    )
    build_seamless_loop(
        "howling_wind_cc0.ogg",
        "ambience_desert_breeze.wav",
        start_s=1.5,
        loop_len_s=8.0,
        xfade_s=1.2,
        af_filter="lowpass=f=950,highpass=f=90,volume=0.36",
    )

    print("All 10 strictly halal CC0 audio assets prepared successfully.")


if __name__ == "__main__":
    main()
