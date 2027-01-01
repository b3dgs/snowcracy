#!/usr/bin/env python3
"""Generates every sound of the game: the effects of the paper map and of the resort, the ambiences and the music.

Usage (from the repository root, Python 3 with NumPy 2.5.3, and FFmpeg with libmp3lame on the path):
    python3 -I scripts/generate-sounds.py [--only name[,name]] [--check]

Writes into game/src/main/resources/com/b3dgs/snowcracy/sounds/ three folders of MP3 files at 44.1 kHz, each with
its provenance.json. --only takes the names below without their extension. --check writes nothing: it decodes the
files which are there, measures them and ends with 1 when one of them breaks a rule given here.

effects/ (mono, 64 kbit/s, the sound starts within 5 ms, the lengths are maxima)
    press.mp3         0.15 s  a finger tap on folded paper: a button
    tick.mp3          0.12 s  a pencil tick: a box or a choice
    point.mp3         0.25 s  a short pencil stroke: a point placed on the map
    lift.mp3          1.0 s   a taut steel cable twangs against a wooden peg: a lift is planned
    run.mp3           0.9 s   a ski edge carves the snow: a run is planned
    build.mp3         0.8 s   two hammer knocks on wood: a building or snow cannons are planned
    erase.mp3         0.45 s  a rubber on paper: remove, undo
    refuse.mp3        0.35 s  a dull muffled double knock: not possible
    coins.mp3         0.6 s   a few coins: money moves
    unfold.mp3        0.8 s   a large paper map is unfolded or turned: the town, a new map
    postcard.mp3      0.9 s   a card slips on a table, one small bright bell: something happens, good or a proposal
    trouble.mp3       1.1 s   the same card with a low cowbell, concerned and not alarming: a trouble
    breakdown.mp3     1.4 s   a metal clank and a cable which slows to a stop: a lift breaks down
    bell.mp3          5 s     one stroke of a village church bell, far away: hum, prime, minor third, quint, nominal
    season-opens.mp3  7 s     a warm alphorn call on natural harmonics with a few cowbells: the winter starts
    season-ends.mp3   6 s     the calm falling answer of the alphorn: the winter ends
    rocket.mp3        1.1 s   the soft breath of a firework rocket which rises and thins out, with a faint whistle
    burst.mp3         1.9 s   a firework opens high over the valley: a round deep thump and its echo from the slopes
    crackle.mp3       1.5 s   the gold sparks of a firework crackle as they fall: many tiny dry pops which die out
    cheers.mp3        2.5 s   a small crowd on the snow front cheers and claps with gloves, warm and far, no word
    avalanche.mp3     6 s     a slab breaks with a far muffled crack, then its low rumble swells across the valley
    blast.mp3         2.5 s   a small charge set off over the snow, far away: a dull round boom and two soft echoes

ambience/ (mono, 64 kbit/s, seamless loops between 7 and 9.9 s, all of different lengths, about -26 LUFS)
    wind.mp3 soft mountain wind, gale.mp3 howling gusts, rain.mp3, birds.mp3 a few alpine birds of a mild morning,
    crickets.mp3 a summer night, brook.mp3 a small mountain stream, lifts.mp3 the hum of a ropeway and the clack of
    its grips over the pulleys, skiers.mp3 ski edges near and far with faint cheerful voices, crowd.mp3 the murmur
    and the footsteps of a village street, cannons.mp3 the hiss and the fan of snow cannons at night, far away.

music/ (stereo, 96 kbit/s joint stereo, 80 to 120 s, each with its beginning and its end, about -20 LUFS)
    first-tracks.mp3    winter morning: D major, zither over a guitar, clear and unhurried
    busy-slopes.mp3     busy winter day: G major, a light waltz
    lamplight.mp3       winter evening and night: F major, a music box over a harmonium
    green-season.mp3    no snow: A major, a lazy swung guitar with a hint of accordion
    village-square.mp3  the town: C major, walking tempo, accordion and pizzicato bass

The interface of the game is a paper map: its sounds are paper, pencil, rubber and wood. The sounds of the resort
are the objects of a mountain: steel cable, ski edges, cowbells, a church bell, an alphorn. Nothing is an electronic
beep and everything has a soft top end, since several are heard hundreds of times.

Everything is synthesised here, without sample, without third-party material and without generative audio model:
filtered noise, struck modes (wood, metal, bells), waveguide plucked strings with a tuned fractional delay, free
reeds and horns from tables of harmonics, voices from harmonics under moving formants, and a room made of decaying
noise. The melodies, the harmonies and the alphorn calls are original and written below as text. A loop is built
on a circle: its noises are filtered in the frequency domain, its slow movements are periodic and its events wrap
around the end, so the last sample joins the first. The MP3 files keep their LAME header, whose delay and padding a
decoder needs to play a loop without a gap.

Two runs give the same bytes on the same machine: every random choice comes from a fixed seed, nothing reads a
clock and FFmpeg writes no date nor version. The files are made in four processes at most, in about one minute.

Nobody listened to these files: the script cannot hear. --check measures instead: length after decoding, loudness
(EBU R 128, by FFmpeg) and true peak, clipping, mean, the start and the end of the effects, the joint of the loops
(jump of the samples and of the short-term energy compared with the rest of the file), the tuning of the strings
and of the melody notes in the decoded music, the partials of the bell, the harmony of each score, silences, dull
passages and the balance of brightness between the pieces.
"""
import json
import math
import multiprocessing
import os
import re
import subprocess
import sys
import zlib

import numpy

sys.dont_write_bytecode = True

HERE = os.path.dirname(os.path.abspath(__file__))
FOLDER = os.path.join(HERE, "..", "game", "src", "main", "resources", "com", "b3dgs", "snowcracy", "sounds")
SCRIPT = "scripts/generate-sounds.py"
FFMPEG = "ffmpeg"

RATE = 44100
PROCESSES = 4
# Loudness targets (LUFS, integrated) and the ceiling of the true peak of the music (dB).
AMBIENCE_LOUDNESS = -26.0
MUSIC_LOUDNESS = -20.0
MUSIC_PEAK = -3.0
MUSIC_BYTES = 7 * 1000 * 1000


# ---------------------------------------------------------------------------------------------------------------
# Signal tools
# ---------------------------------------------------------------------------------------------------------------

def generator(name):
    """Random generator of a named thing, always the same for the same name."""
    return numpy.random.Generator(numpy.random.PCG64(zlib.crc32(name.encode("ascii"))))


def decibels(value):
    """Linear factor of a level in decibels."""
    return 10.0 ** (value / 20.0)


def level(value):
    """Level in decibels of a linear amplitude."""
    return 20.0 * math.log10(max(float(value), 1e-12))


def fast(length):
    """Smallest power of two which holds a length, for a quick transform."""
    size = 1
    while size < length:
        size *= 2
    return size


def band(freqs, low=None, high=None, order=2):
    """Smooth magnitude of a band between two frequencies, either of which may be left open."""
    response = numpy.ones_like(freqs)
    if low:
        response = response / numpy.sqrt(1.0 + (low / numpy.maximum(freqs, 1e-6)) ** (2 * order))
    if high:
        response = response / numpy.sqrt(1.0 + (freqs / high) ** (2 * order))
    return response


def shape(signal, response, circular=True):
    """Filters a signal by a magnitude given as a function of the frequency, on a circle or with a silent margin."""
    count = len(signal)
    size = count if circular else fast(count + RATE // 4)
    spectrum = numpy.fft.rfft(signal, size)
    return numpy.fft.irfft(spectrum * response(numpy.fft.rfftfreq(size, 1.0 / RATE)), size)[:count]


def smooth_curve(value):
    """Smooth step of a curve from 0 to 1, flat at both ends."""
    value = numpy.clip(value, 0.0, 1.0)
    return value * value * (3.0 - 2.0 * value)


def unit(signal):
    """Signal scaled to a root mean square of one."""
    return signal / max(math.sqrt(float(numpy.mean(signal * signal))), 1e-12)


def noise(random, count, low=None, high=None, order=2):
    """Periodic noise of a band, with a root mean square of one."""
    return unit(shape(random.standard_normal(count), lambda freqs: band(freqs, low, high, order)))


def slow(random, count, rate):
    """Periodic slow random curve between 0 and 1, which moves about rate times a second."""
    curve = shape(random.standard_normal(count), lambda freqs: band(freqs, None, rate, 3))
    return (curve - curve.min()) / max(curve.max() - curve.min(), 1e-12)


def gliding(random, count, centre, width):
    """Noise of a width around a centre frequency which moves, given for each sample."""
    spectrum = numpy.fft.fft(random.standard_normal(count) + 1j * random.standard_normal(count))
    base = numpy.fft.ifft(spectrum * band(numpy.abs(numpy.fft.fftfreq(count, 1.0 / RATE)), None, width / 2.0))
    return unit((base * numpy.exp(2j * math.pi * numpy.cumsum(centre) / RATE)).real)


def wander(random, count, centre, octaves, rate, width):
    """Periodic narrow noise whose centre frequency wanders by so many octaves: the whistle of the wind."""
    freq = centre * 2.0 ** (octaves * (2.0 * slow(random, count, rate) - 1.0))
    freq *= round(freq.sum() / RATE) * RATE / freq.sum()
    return gliding(random, count, freq, width)


def scatter(target, start, signal):
    """Adds a signal at a place of a loop, around its end when it passes it."""
    count = len(target)
    start %= count
    first = min(len(signal), count - start)
    target[start:start + first] += signal[:first]
    if first < len(signal):
        target[:len(signal) - first] += signal[first:]


def around(signal, impulse):
    """Convolution of a loop with an impulse response, around its end."""
    return numpy.fft.irfft(numpy.fft.rfft(signal) * numpy.fft.rfft(impulse, len(signal)), len(signal))


def seconds(count):
    """Times of the samples of a signal of that many samples."""
    return numpy.arange(count) / RATE


def ring(count, partials, start=0.0):
    """Struck body: sum of decaying modes, each (frequency, amplitude, time constant), from a time on."""
    time = seconds(count) - start
    live = time >= 0.0
    out = numpy.zeros(count)
    for freq, amount, decay in partials:
        out[live] += amount * numpy.exp(-time[live] / decay) * numpy.sin(2.0 * math.pi * freq * time[live])
    return out


def burst(random, count, low, high, decay, start=0.0, attack=0.0005):
    """Short puff of noise of a band which decays, from a time on."""
    time = seconds(count) - start
    live = time >= 0.0
    out = numpy.zeros(count)
    out[live] = numpy.minimum(time[live] / attack, 1.0) * numpy.exp(-time[live] / decay)
    return out * noise(random, count, low, high)


def table(amounts, size=2048):
    """One cycle of a wave made of harmonics, with one more point to read it around."""
    phase = 2.0 * math.pi * numpy.arange(size + 1) / size
    wave = numpy.zeros(size + 1)
    for index, amount in enumerate(amounts):
        wave += amount * numpy.sin((index + 1) * phase)
    return wave / max(numpy.abs(wave).max(), 1e-12)


def oscillate(wave, cycles):
    """Reads a table at a phase given in cycles."""
    size = len(wave) - 1
    return numpy.interp((cycles % 1.0) * size, numpy.arange(size + 1), wave)


def fade(signal, start, end):
    """Fades the beginning and the end of a signal, by so many seconds each."""
    out = signal.copy()
    first = min(int(start * RATE), len(out))
    last = min(int(end * RATE), len(out))
    if first:
        out[:first] *= 0.5 - 0.5 * numpy.cos(math.pi * numpy.arange(first) / first)
    if last:
        out[-last:] *= 0.5 + 0.5 * numpy.cos(math.pi * (numpy.arange(last) + 1) / last)
    return out


def convolve(signal, impulse):
    """Convolution of a signal with an impulse response, as long as the signal."""
    size = fast(len(signal) + len(impulse))
    return numpy.fft.irfft(numpy.fft.rfft(signal, size) * numpy.fft.rfft(impulse, size), size)[:len(signal)]


def room(random, length, decays, early=0.06, dry=0.0):
    """Impulse response of a room: a few early reflections, then noise which decays faster in the high bands.

    Its energy is one, so a steady sound comes out of it about as loud as it went in.
    """
    count = int(length * RATE)
    time = seconds(count)
    tail = numpy.zeros(count)
    for (low, high), decay, amount in zip(((70, 500), (500, 2800), (2800, 8000)), decays, (1.0, 1.0, 0.55)):
        tail += amount * noise(random, count, low, high) * 10.0 ** (-3.0 * time / decay)
    tail *= numpy.minimum(time / 0.025, 1.0)
    for index in range(7):
        place = int(random.uniform(0.006, early) * RATE)
        tail[place] += 25.0 * 0.8 ** index * random.choice((-1.0, 1.0))
    tail /= math.sqrt(float(numpy.sum(tail * tail)))
    tail[0] += dry
    return tail


def weighted(signal):
    """K-weighting of ITU-R BS.1770 applied to a signal, as a magnitude: enough for an energy."""
    def response(freqs):
        omega = numpy.exp(-2j * math.pi * freqs / RATE)
        gain = 10.0 ** (4.0 / 40.0)
        angle = 2.0 * math.pi * 1500.0 / RATE
        alpha = math.sin(angle) / math.sqrt(2.0)
        root = 2.0 * math.sqrt(gain) * alpha
        cosine = math.cos(angle)
        shelf = (gain * ((gain + 1) + (gain - 1) * cosine + root)
                 - 2.0 * gain * ((gain - 1) + (gain + 1) * cosine) * omega
                 + gain * ((gain + 1) + (gain - 1) * cosine - root) * omega ** 2) / (
                     ((gain + 1) - (gain - 1) * cosine + root) + 2.0 * ((gain - 1) - (gain + 1) * cosine) * omega
                     + ((gain + 1) - (gain - 1) * cosine - root) * omega ** 2)
        angle = 2.0 * math.pi * 38.0 / RATE
        alpha = math.sin(angle)
        cosine = math.cos(angle)
        high = ((1 + cosine) / 2.0 * (1.0 - 2.0 * omega + omega ** 2)) / (
            (1 + alpha) - 2.0 * cosine * omega + (1 - alpha) * omega ** 2)
        return numpy.abs(shelf * high)
    return shape(signal, response, circular=False)


def loudness(channels):
    """Integrated loudness of the channels of a programme, in LUFS, with the two gates of EBU R 128."""
    block = int(0.4 * RATE)
    step = block // 4
    power = 0.0
    for channel in channels:
        total = numpy.concatenate(((0.0,), numpy.cumsum(weighted(channel) ** 2)))
        starts = numpy.arange(0, len(channel) - block + 1, step)
        power = power + (total[starts + block] - total[starts]) / block
    power = numpy.atleast_1d(power)
    blocks = -0.691 + 10.0 * numpy.log10(numpy.maximum(power, 1e-12))
    kept = blocks > -70.0
    if not kept.any():
        return -70.0
    gate = -0.691 + 10.0 * math.log10(float(power[kept].mean())) - 10.0
    kept &= blocks > gate
    return -0.691 + 10.0 * math.log10(float(power[kept].mean()))


def true_peak(signal):
    """Highest value between the samples of a signal, read four times finer around its highest samples."""
    size = 4096
    top = float(numpy.abs(signal).max())
    best = top
    for start in range(0, len(signal), size // 2):
        piece = signal[start:start + size]
        if len(piece) > 64 and numpy.abs(piece).max() > 0.8 * top:
            window = numpy.clip(numpy.hanning(len(piece)) * 4.0, 0.0, 1.0)
            fine = numpy.fft.irfft(numpy.fft.rfft(piece * window), 4 * len(piece)) * 4.0
            best = max(best, float(numpy.abs(fine[len(piece):3 * len(piece)]).max()))
    return best


def limit(channels, ceiling):
    """Holds the peaks of the channels under a ceiling: the gain goes down before a peak and comes back after."""
    block = 32
    count = len(channels[0]) // block * block
    peak = numpy.max([numpy.abs(channel[:count]).reshape(-1, block).max(axis=1) for channel in channels], axis=0)
    gain = numpy.minimum(1.0, ceiling / numpy.maximum(peak, 1e-9))
    wide = numpy.pad(gain, 6, mode="edge")
    gain = numpy.min([wide[index:index + len(gain)] for index in range(13)], axis=0)
    gain = numpy.convolve(numpy.pad(gain, 6, mode="edge"), numpy.hanning(15)[1:-1] / numpy.hanning(15).sum(), "valid")
    curve = numpy.interp(numpy.arange(len(channels[0])), numpy.arange(len(gain)) * block + block / 2.0, gain)
    return [channel * curve for channel in channels]


# ---------------------------------------------------------------------------------------------------------------
# Instruments
# ---------------------------------------------------------------------------------------------------------------

def lagrange(delay):
    """Four weights which delay a signal by a fraction of a sample, between one and two samples."""
    weights = numpy.ones(4)
    for index in range(4):
        for other in range(4):
            if other != index:
                weights[index] *= (delay - other) / (index - other)
    return weights


def string(random, freq, length, decay, damping, hardness, position):
    """Plucked string as a waveguide: a loop of one period, damped, whose fractional delay is tuned.

    The loop holds a whole delay, a symmetric damping filter of one sample and a third-order interpolation for the
    rest of the period, so that the pitch is the one asked. The pluck is the first period: harmonics of a string
    released at a position, rounded by the softness of the finger. Runs a whole period at a time.
    """
    period = RATE / freq
    whole = int(period)
    lag = whole - 2
    kernel = numpy.convolve((damping, 1.0 - 2.0 * damping, damping), lagrange(1.0 + period - whole))
    kernel = kernel * 10.0 ** (-3.0 / (freq * decay))
    count = int(length * RATE)
    index = numpy.arange(1, max(min(whole // 2, int(6.0 * hardness / freq) + 2), 2))
    amounts = numpy.sin(index * math.pi * position) / index / (1.0 + (index * freq / hardness) ** 2)
    amounts = amounts * (1.0 + 0.2 * random.standard_normal(len(index)))
    phases = 0.5 * random.standard_normal(len(index))
    place = numpy.arange(whole) / period
    pluck = numpy.zeros(whole)
    for harmonic, amount, phase in zip(index, amounts, phases):
        pluck += amount * numpy.sin(2.0 * math.pi * harmonic * place + phase)
    pluck /= numpy.abs(pluck).max()
    head = lag + 5
    out = numpy.zeros(head + count + whole + lag)
    out[head:head + whole] = pluck
    for start in range(head, head + count, lag):
        out[start:start + lag] += numpy.convolve(out[start - head:start], kernel, "valid")
    return out[head:head + count]


def reed(freq, length, strength, kind):
    """Free reed under bellows: an accordion of two reeds slightly apart, or the single mellow reed of a harmonium."""
    count = int((length + 0.22) * RATE)
    time = seconds(count)
    harmonics = numpy.arange(1, max(int(6500.0 / freq), 2) + 1)
    if kind == "accordion":
        amounts = numpy.where(harmonics % 2 == 1, 1.0, 0.55) / harmonics / numpy.sqrt(
            1.0 + (harmonics * freq / 3200.0) ** 4)
        voices = ((1.002, 1.0), (0.998, 0.8))
        attack, release = 0.045, 0.14
    else:
        amounts = 1.0 / harmonics ** 1.25 / numpy.sqrt(1.0 + (harmonics * freq / 2000.0) ** 4)
        voices = ((1.0, 1.0), (2.0, 0.12))
        attack, release = 0.16, 0.22
    wave = table(amounts)
    out = numpy.zeros(count)
    for ratio, amount in voices:
        out += amount * oscillate(wave, freq * ratio * time)
    envelope = (1.0 - numpy.exp(-time / attack)) * numpy.where(
        time < length, 1.0, numpy.exp(-numpy.maximum(time - length, 0.0) / (release / 3.0)))
    swell = 1.0 + 0.08 * numpy.sin(math.pi * numpy.minimum(time / max(length, 0.05), 1.0))
    return fade(out * envelope * swell * strength, 0.0, 0.03)


def tine(random, freq, strength, kind):
    """Struck bar of a glockenspiel, or plucked tooth of a music box: a few inharmonic modes."""
    if kind == "glock":
        long = min(2.4 * (880.0 / freq) ** 0.6, 3.0)
        partials = ((freq, 1.0, long / 6.9), (freq * 2.756, 0.28 * strength, 0.05), (freq * 5.404, 0.1 * strength, 0.018))
        click = (1800.0, 6500.0, 0.0015, 0.05)
    else:
        long = min(2.0 * (1000.0 / freq) ** 0.5, 3.2)
        partials = ((freq * 1.0006, 1.0, long / 6.9), (freq * 0.9994, 0.5, long / 8.5), (freq * 2.0, 0.2, 0.15),
                    (freq * 6.27, 0.3 * strength, 0.06))
        click = (2500.0, 7000.0, 0.0015, 0.07)
    count = int(long * RATE)
    out = ring(count, partials) + click[3] * burst(random, count, click[0], click[1], click[2])
    return fade(out * strength, 0.0003, 0.05)


def brush(random, strength, sweep):
    """Brush on a snare skin: a sweep, or a lighter tap."""
    if sweep:
        count = int(0.32 * RATE)
        time = seconds(count)
        out = noise(random, count, 1500, 6000, 1) * numpy.minimum(time / 0.03, 1.0) * numpy.exp(-time / 0.075)
    else:
        count = int(0.12 * RATE)
        out = burst(random, count, 600, 3800, 0.018, attack=0.002) + 0.4 * ring(count, ((190.0, 1.0, 0.02),))
    return fade(out * strength, 0.0, 0.02)


VOWELS = ((800, 1200, 2500), (500, 1800, 2500), (320, 2200, 2900), (500, 900, 2400), (350, 800, 2300), (650, 1500, 2450))


def voice(random, curve, first, second, softness=1.0):
    """Syllable without a word: harmonics of a pitch curve under formants which glide from a vowel to another."""
    count = len(curve)
    cycles = numpy.cumsum(curve) / RATE
    glide = numpy.linspace(0.0, 1.0, count)
    out = numpy.zeros(count)
    for harmonic in range(1, int(3400.0 / curve.max()) + 1):
        amounts = []
        for freq, vowel in ((harmonic * curve[0], first), (harmonic * curve[-1], second)):
            amounts.append(sum(gain * math.exp(-0.5 * ((freq - formant) / width) ** 2)
                               for formant, width, gain in zip(vowel, (110.0, 150.0, 220.0), (1.0, 0.5, 0.2))) + 0.02)
        amount = (amounts[0] * (1.0 - glide) + amounts[1] * glide) / harmonic ** (0.4 * softness)
        out += amount * numpy.sin(2.0 * math.pi * harmonic * cycles + random.uniform(0.0, 6.28))
    return out * numpy.sin(math.pi * numpy.linspace(0.0, 1.0, count)) ** 0.7


def horn(random, freq, length, strength):
    """Alphorn note: a long wooden horn, soft at the lips, brighter as it gets louder, with a little breath."""
    count = int((length + 0.3) * RATE)
    time = seconds(count)
    harmonics = numpy.arange(1, int(6000.0 / freq) + 1)
    mellow = table(1.0 / harmonics / numpy.sqrt(1.0 + (harmonics * freq / 650.0) ** 4))
    bright_wave = table(1.0 / harmonics ** 0.8 / numpy.sqrt(1.0 + (harmonics * freq / 1900.0) ** 4))
    cycles = freq * (time + 0.012 * 0.04 * numpy.exp(-time / 0.04))
    envelope = (1.0 - numpy.exp(-time / 0.03)) * numpy.where(
        time < length, 1.0, numpy.exp(-numpy.maximum(time - length, 0.0) / 0.06))
    envelope *= 0.8 + 0.2 * numpy.sin(math.pi * numpy.minimum(time / length, 1.0)) ** 0.6
    colour = numpy.clip(0.15 + 0.55 * envelope * strength, 0.0, 1.0)
    out = envelope * ((1.0 - colour) * oscillate(mellow, cycles) + colour * oscillate(bright_wave, cycles))
    out += 0.02 * envelope * noise(random, count, 300, 2200, 1)
    return fade(out * strength, 0.0, 0.02)


def call(random, count, notes, fundamental=46.25):
    """Alphorn phrase on the natural harmonics of its tube: each note (harmonic, start, length, strength)."""
    out = numpy.zeros(count)
    for harmonic, start, length, strength in notes:
        note = horn(random, harmonic * fundamental, length, strength)
        place = int(start * RATE)
        note = note[:max(count - place, 0)]
        out[place:place + len(note)] += note
    return out


def cowbell(random, freq, length, far=False):
    """Hammered sheet cowbell: clanky inharmonic modes, each of them double so that it warbles."""
    count = int(length * RATE)
    partials = []
    for ratio, amount, decay in ((1.0, 1.0, 0.45), (1.19, 0.25, 0.3), (1.52, 0.7, 0.3), (2.06, 0.4, 0.22),
                                 (2.71, 0.3, 0.14), (3.42, 0.2, 0.09), (4.3, 0.1, 0.06)):
        split = 1.0 + random.uniform(0.002, 0.006)
        partials.append((freq * ratio, amount, decay))
        partials.append((freq * ratio * split, amount * 0.6, decay * 0.8))
    out = ring(count, partials) + 0.25 * burst(random, count, 600, 3500, 0.004)
    return shape(out, lambda freqs: band(freqs, None, 2200.0 if far else 4200.0, 1), circular=False)


def valley(random, signal, amount):
    """Mountain air around a sound: an echo from the other slope and a long soft reverberation."""
    echo = numpy.zeros(len(signal))
    place = int(0.42 * RATE)
    echo[place:] = shape(signal, lambda freqs: band(freqs, None, 1500.0, 1), circular=False)[:len(signal) - place]
    wet = convolve(signal + 0.5 * echo, room(random, 2.4, (2.4, 1.9, 0.8), early=0.1))
    return signal + 0.22 * echo + amount * wet


# ---------------------------------------------------------------------------------------------------------------
# Effects
# ---------------------------------------------------------------------------------------------------------------

def knock(random, count, start, tuning, strength):
    """Hammer knock on a plank."""
    partials = ((330.0 * tuning, 1.0, 0.045), (790.0 * tuning, 0.6, 0.028), (1420.0 * tuning, 0.35, 0.016),
                (2350.0 * tuning, 0.2, 0.009))
    return strength * (ring(count, partials, start) + 0.5 * burst(random, count, 900, 5000, 0.003, start))


def card(random, count):
    """Card slipped on a table: a short rough slide which ends in a light tap."""
    time = seconds(count)
    slide = noise(random, count, 700, 4500, 1) * numpy.minimum(time / 0.003, 1.0) * numpy.exp(-time / 0.07)
    slide *= 1.0 + 0.4 * noise(random, count, None, 120)
    slide *= time < 0.2
    tap = 0.9 * ring(count, ((240.0, 1.0, 0.012), (520.0, 0.5, 0.008)), 0.17)
    return 0.5 * slide + tap + 0.4 * burst(random, count, 800, 4000, 0.004, 0.17)


def effect_press(random, count):
    """Finger tap on folded paper."""
    thump = ring(count, ((170.0, 1.0, 0.014), (320.0, 0.5, 0.009)))
    paper = burst(random, count, 900, 5000, 0.009) * (1.0 + 0.5 * noise(random, count, None, 700))
    return thump + 0.45 * paper


def effect_tick(random, count):
    """Pencil tick: the point of a pencil taps the paper."""
    return (ring(count, ((900.0, 0.6, 0.006), (2100.0, 1.0, 0.004), (3400.0, 0.5, 0.0025)))
            + 0.8 * burst(random, count, 2000, 7000, 0.002))


def effect_point(random, count):
    """Short pencil stroke: the point lands, then draws a grainy line."""
    time = seconds(count)
    stroke = noise(random, count, 1500, 6000, 1) * (1.0 + 0.6 * noise(random, count, None, 400))
    stroke *= numpy.minimum(time / 0.008, 1.0) * numpy.clip((0.21 - time) / 0.1, 0.0, 1.0) ** 1.5
    return 0.5 * effect_tick(random, count) + 0.35 * stroke


def effect_lift(random, count):
    """Taut steel cable plucked against a wooden peg: a stiff string whose pitch settles, and the knock of the peg."""
    time = seconds(count)
    out = numpy.zeros(count)
    bend = time + 0.014 * 0.05 * (1.0 - numpy.exp(-time / 0.05))
    for index in range(1, 40):
        freq = 98.0 * index * math.sqrt(1.0 + 0.00035 * index * index)
        amount = math.sin(index * math.pi * 0.13) / index ** 0.75
        out += amount * numpy.exp(-time * (2.2 + 0.012 * index * index)) * numpy.sin(2.0 * math.pi * freq * bend)
    peg = ring(count, ((520.0, 1.0, 0.022), (1180.0, 0.6, 0.014), (1900.0, 0.3, 0.008)))
    return out / numpy.abs(out).max() + 0.5 * peg + 0.25 * burst(random, count, 900, 5000, 0.003)


def effect_run(random, count):
    """Ski edge carving a turn: a hiss which starts on the edge and sinks into the snow."""
    time = seconds(count)
    edge = gliding(random, count, 1400.0 + 2000.0 * numpy.exp(-time / 0.25), 1600.0)
    snow = noise(random, count, 700, 5500, 1)
    envelope = numpy.minimum(time / 0.004, 1.0) * (0.6 + 0.4 * numpy.minimum(time / 0.2, 1.0))
    envelope *= numpy.clip((0.86 - time) / 0.55, 0.0, 1.0) ** 1.6
    return (edge + 0.5 * snow) * envelope * (1.0 + 0.25 * noise(random, count, None, 60))


def effect_build(random, count):
    """Two hammer knocks on wood."""
    return knock(random, count, 0.0, 1.0, 1.0) + knock(random, count, 0.3, 1.07, 0.85)


def effect_erase(random, count):
    """Rubber on paper: three strokes, to and fro."""
    time = seconds(count)
    out = numpy.zeros(count)
    for index, (start, length, high) in enumerate(((0.0, 0.13, 2400.0), (0.14, 0.12, 1900.0), (0.27, 0.14, 2300.0))):
        place = numpy.clip((time - start) / length, 0.0, 1.0)
        hump = numpy.sin(math.pi * place) ** 0.7
        if index == 0:
            hump = numpy.maximum(hump, numpy.minimum(time / 0.003, 1.0) * (place < 0.5))
        out += hump * noise(random, count, 250, high, 1) * (1.0 - 0.12 * index)
    return out * (1.0 + 0.45 * noise(random, count, None, 90))


def effect_refuse(random, count):
    """Dull muffled double knock, the second lower and softer."""
    out = numpy.zeros(count)
    for start, tuning, strength in ((0.0, 1.0, 1.0), (0.14, 0.86, 0.75)):
        out += strength * (ring(count, ((95.0 * tuning, 1.0, 0.03), (160.0 * tuning, 0.6, 0.022)), start)
                           + 0.35 * burst(random, count, 100, 500, 0.01, start))
    return shape(out, lambda freqs: band(freqs, None, 700.0), circular=False)


def effect_coins(random, count):
    """A few coins which clink on each other."""
    out = numpy.zeros(count)
    for start, freq, strength in ((0.0, 2350.0, 1.0), (0.06, 2900.0, 0.6), (0.13, 2100.0, 0.85), (0.21, 2650.0, 0.55),
                                  (0.25, 3150.0, 0.4), (0.33, 2450.0, 0.5)):
        decay = random.uniform(0.035, 0.07)
        split = 1.0 + random.uniform(0.004, 0.012)
        partials = ((freq, 1.0, decay), (freq * split, 0.6, decay * 0.8), (freq * 1.63, 0.5, decay * 0.6),
                    (freq * 2.31, 0.25, decay * 0.4))
        out += strength * (ring(count, partials, start) + 0.2 * burst(random, count, 1500, 6000, 0.002, start))
    return out


def effect_unfold(random, count):
    """Large paper map unfolded: the crackle of two creases over the breath of the moving sheet."""
    time = seconds(count)
    density = 0.012 * (numpy.exp(-((time - 0.12) / 0.11) ** 2) + 0.8 * numpy.exp(-((time - 0.44) / 0.14) ** 2)) + 0.0015
    sparks = (random.random(count) < density) * random.lognormal(0.0, 0.7, count)
    sparks[0] = 2.0
    grain = burst(random, int(0.02 * RATE), 1200, 7000, 0.003)
    crackle = convolve(sparks, grain)
    breath = noise(random, count, 300, 3000, 1) * (0.25 + numpy.sin(math.pi * numpy.minimum(time / 0.7, 1.0)) ** 2)
    return (crackle / numpy.abs(crackle).max() + 0.12 * breath) * numpy.clip((0.77 - time) / 0.25, 0.0, 1.0)


def effect_postcard(random, count):
    """Card slipped on a table, then one small bright bell."""
    partials = []
    for ratio, amount, decay in ((1.0, 1.0, 0.2), (2.01, 0.4, 0.13), (2.99, 0.2, 0.08), (4.17, 0.1, 0.045)):
        partials.append((1320.0 * ratio, amount, decay))
        partials.append((1320.0 * ratio * 1.0035, amount * 0.5, decay * 0.85))
    return 0.55 * card(random, count) + ring(count, partials, 0.2) + 0.15 * burst(random, count, 1500, 6000, 0.002, 0.2)


def effect_trouble(random, count):
    """The same card, then a low cowbell: concerned, not alarming."""
    bell = cowbell(random, 247.0, 0.85)
    out = 0.55 * card(random, count)
    place = int(0.2 * RATE)
    out[place:place + len(bell)] += bell[:count - place] * 0.9
    return out


def effect_breakdown(random, count):
    """Metal clank, then the sheave and its cable slow down to a stop."""
    time = seconds(count)
    clank = ring(count, ((430.0, 1.0, 0.11), (1010.0, 0.8, 0.08), (1730.0, 0.5, 0.05), (2650.0, 0.35, 0.035),
                         (3900.0, 0.2, 0.02))) + 0.5 * burst(random, count, 500, 5000, 0.006)
    rate = 24.0 * numpy.clip(1.0 - (time - 0.08) / 1.12, 0.0, 1.0) ** 1.3 * (time > 0.08)
    turns = numpy.cumsum(rate) / RATE
    clacks = numpy.zeros(count)
    for place in numpy.nonzero(numpy.diff(numpy.floor(turns)) > 0)[0]:
        clacks += (0.25 + 0.75 * rate[place] / 24.0) * ring(
            count, ((380.0, 1.0, 0.014), (900.0, 0.5, 0.009), (1650.0, 0.25, 0.005)), time[place])
    harmonics = numpy.arange(1, 12)
    drone = oscillate(table(1.0 / harmonics ** 1.3), numpy.cumsum(45.0 + 95.0 * rate / 24.0) / RATE)
    drone *= (rate / 24.0) ** 0.7
    return clank + 0.45 * clacks + 0.5 * shape(drone, lambda freqs: band(freqs, None, 600.0), circular=False)


# Prime of the church bell in Hz, and its tuned partials: ratio to the prime, amplitude, time constant in seconds.
BELL_PRIME = 392.0
BELL_PARTIALS = ((0.5, 0.55, 1.5), (1.0, 0.7, 1.15), (2.0 ** (3.0 / 12.0), 0.6, 0.95), (1.5, 0.22, 0.7),
                 (2.0, 1.0, 0.75), (2.51, 0.22, 0.4), (3.01, 0.25, 0.33), (4.07, 0.12, 0.22))


def effect_bell(random, count):
    """One stroke of a village church bell, far away: the five partials of a tuned bell and a few above."""
    partials = []
    for ratio, amount, decay in BELL_PARTIALS:
        partials.append((BELL_PRIME * ratio, amount, decay))
        partials.append((BELL_PRIME * ratio * (1.0 + random.uniform(0.0006, 0.0014)), amount * 0.45, decay * 0.9))
    out = ring(count, partials) + 0.3 * burst(random, count, 300, 2500, 0.012)
    out = shape(out, lambda freqs: band(freqs, None, 3200.0, 1), circular=False)
    return out + 0.6 * convolve(out, room(random, 2.6, (2.6, 2.0, 0.9), early=0.12))


def effect_season_opens(random, count):
    """Alphorn call which rises on the natural harmonics, with a few cowbells from the pasture."""
    notes = ((6, 0.0, 0.5, 0.7), (8, 0.5, 0.45, 0.8), (10, 0.95, 0.9, 0.9), (9, 1.85, 0.3, 0.75), (8, 2.15, 0.35, 0.75),
             (10, 2.5, 0.5, 0.85), (12, 3.0, 1.9, 1.0))
    out = valley(random, call(random, count, notes), 0.5)
    bells = numpy.zeros(count)
    for start, freq, strength in ((0.0, 620.0, 0.6), (0.9, 505.0, 0.8), (1.55, 700.0, 0.45), (2.7, 560.0, 0.7),
                                  (3.3, 620.0, 0.5), (4.3, 505.0, 0.6), (4.9, 760.0, 0.35), (5.5, 560.0, 0.3)):
        bell = cowbell(random, freq, 0.9, far=True) * strength
        place = int(start * RATE)
        bells[place:place + len(bell)] += bell[:count - place]
    bells = valley(random, bells, 0.4)
    return out / numpy.abs(out).max() + 0.13 * bells / numpy.abs(bells).max()


def effect_season_ends(random, count):
    """Calm falling answer of the alphorn, down to the low note of the tube."""
    notes = ((10, 0.0, 0.9, 0.8), (8, 0.9, 0.55, 0.7), (9, 1.45, 0.35, 0.65), (8, 1.8, 0.5, 0.7), (6, 2.3, 0.9, 0.7),
             (4, 3.2, 1.6, 0.75))
    return valley(random, call(random, count, notes), 0.5)


def effect_rocket(random, count):
    """Rocket of a firework which rises: a breath whose pitch climbs and narrows, and a faint airy whistle above."""
    time = seconds(count)
    place = time / time[-1]
    centre = 420.0 + 2300.0 * place ** 1.4
    breath = gliding(random, count, centre, 1500.0) * (1.0 - place) + gliding(random, count, centre, 500.0) * place
    air = noise(random, count, 300, 2400, 1) * (1.0 - place) ** 2
    whistle = gliding(random, count, 1700.0 + 1500.0 * place ** 0.8, 70.0)
    whistle *= numpy.sin(math.pi * numpy.clip((place - 0.12) / 0.8, 0.0, 1.0)) ** 1.5
    envelope = numpy.minimum(time / 0.004, 1.0) * (0.35 + 0.65 * numpy.sin(math.pi * numpy.minimum(place / 0.7, 0.5)))
    envelope *= numpy.clip((1.0 - place) / 0.62, 0.0, 1.0) ** 1.7
    return (breath + 0.45 * air + 0.13 * whistle) * envelope * (1.0 + 0.2 * noise(random, count, None, 40))


def effect_burst(random, count):
    """Firework which opens far above: a round thump which sinks, its air, and two echoes from the slopes."""
    time = seconds(count)
    length = int(0.7 * RATE)
    short = seconds(length)
    sweep = numpy.cumsum(52.0 + 70.0 * numpy.exp(-short / 0.05)) / RATE
    thump = numpy.sin(2.0 * math.pi * sweep) * numpy.exp(-short / 0.16)
    thump += 0.4 * numpy.sin(4.0 * math.pi * sweep + 0.6) * numpy.exp(-short / 0.09)
    thump *= numpy.minimum(short / 0.003, 1.0)
    body = burst(random, length, 70, 520, 0.12, attack=0.003) + 0.3 * burst(random, length, 300, 1500, 0.03,
                                                                            attack=0.002)
    shot = numpy.zeros(count)
    shot[:length] = thump + 0.8 * body
    out = shot.copy()
    for delay, amount, top in ((0.37, 0.34, 700.0), (0.83, 0.17, 420.0)):
        place = int(delay * RATE)
        far = shape(shot, lambda freqs, top=top: band(freqs, None, top, 1), circular=False)
        out[place:] += amount * far[:count - place]
    rumble = noise(random, count, 50, 260, 1) * numpy.minimum(time / 0.05, 1.0) * numpy.exp(-time / 0.55)
    wet = convolve(out, room(random, 1.8, (1.8, 1.2, 0.5), early=0.1))
    return out + 0.45 * wet + 0.05 * rumble


def effect_crackle(random, count):
    """Gold sparks of a firework which crackle as they fall: many tiny dry pops, fewer and fainter to the end."""
    out = numpy.zeros(count)
    length = int(0.012 * RATE)
    short = seconds(length)
    span = count / RATE
    places = span * (1.0 - numpy.sqrt(1.0 - 0.96 * random.uniform(0.0, 1.0, 260)))
    places = numpy.concatenate(([0.0], numpy.sort(places)))
    for place in places:
        strength = random.uniform(0.25, 1.0) ** 2 * math.exp(-place / 0.55)
        low = random.uniform(1100.0, 3000.0)
        pop = noise(random, length, low, low * random.uniform(1.6, 2.6), 1)
        pop *= numpy.minimum(short / 0.0002, 1.0) * numpy.exp(-short / random.uniform(0.0004, 0.0016))
        start = int(place * RATE)
        last = min(start + length, count)
        out[start:last] += strength * pop[:last - start]
    fizz = noise(random, count, 2500, 7000, 1) * numpy.exp(-seconds(count) / 0.4)
    fizz *= 0.5 + 0.5 * slow(random, count, 9.0)
    out = out / numpy.abs(out).max() + 0.025 * fizz
    return out + 0.12 * convolve(out, room(random, 0.7, (0.7, 0.6, 0.35), early=0.08))


def effect_cheers(random, count):
    """Small crowd on the snow front: whoops without a word, the muffled claps of gloved hands, heard from afar."""
    time = seconds(count)
    voices = numpy.zeros(count)
    for index in range(34):
        start = 0.0 if index < 5 else random.uniform(0.0, 1.5) ** 1.3
        length = int(random.uniform(0.45, 1.0) * RATE)
        place = numpy.linspace(0.0, 1.0, length)
        base = random.choice((random.uniform(125.0, 185.0), random.uniform(215.0, 330.0), random.uniform(300.0, 400.0)))
        lift = random.uniform(0.15, 0.55)
        curve = base * (1.0 + lift * numpy.sin(math.pi * place ** random.uniform(0.6, 1.1)) - 0.12 * place)
        curve *= 1.0 + 0.012 * numpy.sin(2.0 * math.pi * random.uniform(4.5, 6.5) * place * length / RATE)
        first = VOWELS[int(random.choice((0, 3, 4, 5)))]
        second = VOWELS[int(random.choice((0, 1, 4, 5)))]
        whoop = voice(random, curve, first, second, softness=1.6) * random.uniform(0.4, 1.0)
        first_sample = int(start * RATE)
        last = min(first_sample + length, count)
        voices[first_sample:last] += whoop[:last - first_sample]
    claps = numpy.zeros(count)
    length = int(0.06 * RATE)
    short = seconds(length)
    for _ in range(16):
        beat = random.uniform(0.2, 0.3)
        moment = random.uniform(0.0, beat)
        tuning = random.uniform(0.75, 1.3)
        strength = random.uniform(0.4, 1.0)
        while moment < 2.2:
            clap = noise(random, length, 280.0 * tuning, 1300.0 * tuning, 1)
            clap *= numpy.minimum(short / 0.0015, 1.0) * numpy.exp(-short / random.uniform(0.007, 0.012))
            start = int(moment * RATE)
            last = min(start + length, count)
            claps[start:last] += strength * random.uniform(0.6, 1.0) * clap[:last - start]
            moment += beat * random.uniform(0.88, 1.12)
    murmur = noise(random, count, 200, 1400, 1) * (0.6 + 0.4 * slow(random, count, 3.0))
    swell = (0.6 + 0.4 * numpy.minimum(time / 0.3, 1.0)) * numpy.clip((2.47 - time) / 1.5, 0.0, 1.0) ** 1.2
    out = (unit(shape(voices, lambda freqs: band(freqs, 220, 2400, 1), circular=False)) + 0.5 * unit(claps) * (
        0.3 + 0.7 * numpy.minimum(time / 0.5, 1.0)) + 0.4 * murmur) * swell
    out = out + 0.7 * convolve(out, room(random, 1.1, (1.1, 0.8, 0.35), early=0.12))
    return shape(out, lambda freqs: band(freqs, 160, 3200, 1), circular=False)


def effect_avalanche(random, count):
    """Avalanche across a valley: the muffled crack of the slab, then a low rumble which swells for 2 s and dies."""
    time = seconds(count)
    # The crack: a dull snap and the thud of the slab which settles, then its echo from the other slope.
    length = int(0.5 * RATE)
    short = seconds(length)
    snap = burst(random, length, 140, 900, 0.022, attack=0.0015) + 0.5 * burst(random, length, 500, 1800, 0.007,
                                                                               attack=0.001)
    sweep = numpy.cumsum(58.0 + 50.0 * numpy.exp(-short / 0.04)) / RATE
    thud = numpy.sin(2.0 * math.pi * sweep) * numpy.exp(-short / 0.11) * numpy.minimum(short / 0.002, 1.0)
    crack = numpy.zeros(count)
    crack[:length] = snap / numpy.abs(snap).max() + 0.8 * thud
    far = shape(crack, lambda freqs: band(freqs, None, 520.0, 1), circular=False)
    place = int(0.46 * RATE)
    crack[place:] += 0.32 * far[:count - place]
    # The rumble: deep snow in motion, which rolls unevenly, with the soft rush of the powder above it.
    swell = smooth_curve((time - 0.25) / 2.0) ** 1.6 * numpy.exp(-numpy.maximum(time - 2.25, 0.0) / 1.05)
    roll = 0.55 + 0.45 * slow(random, count, 5.0)
    deep = noise(random, count, 32, 110, 2) * (0.6 + 0.4 * slow(random, count, 2.0))
    body = noise(random, count, 90, 340, 1) * roll
    rush = noise(random, count, 350, 1500, 1) * (0.5 + 0.5 * slow(random, count, 3.0))
    late = smooth_curve((time - 0.9) / 2.2) * numpy.exp(-numpy.maximum(time - 3.1, 0.0) / 0.8)
    rumble = (1.0 * deep + 0.75 * body) * swell + 0.16 * rush * late
    # Blocks which tumble inside the flow: soft thumps, more of them as it swells.
    thumps = numpy.zeros(count)
    length = int(0.3 * RATE)
    short = seconds(length)
    for _ in range(26):
        moment = 0.7 + 3.3 * random.uniform(0.0, 1.0) ** 0.8
        thump = noise(random, length, 45, random.uniform(140.0, 320.0), 1)
        thump *= numpy.minimum(short / 0.012, 1.0) * numpy.exp(-short / random.uniform(0.04, 0.09))
        start = int(moment * RATE)
        last = min(start + length, count)
        thumps[start:last] += random.uniform(0.3, 1.0) * thump[:last - start]
    rumble += 0.5 * thumps * numpy.interp(time, (0.0, 2.25, 6.0), (0.3, 1.0, 0.1))
    out = 0.5 * crack + 0.30 * rumble
    wet = convolve(out, room(random, 2.6, (2.8, 1.8, 0.6), early=0.12))
    return shape(out + 0.5 * wet, lambda freqs: band(freqs, 28.0, 2600.0, 1), circular=False)


def effect_blast(random, count):
    """Small charge set off over deep snow, heard from the resort: a dull boom, two soft echoes, the valley after."""
    time = seconds(count)
    length = int(0.9 * RATE)
    short = seconds(length)
    # The boom: a round thump which sinks, doubled an octave above so that a small speaker gives it too, and the
    # push of air around it. The snow takes the crack away: nothing sharp is left.
    sweep = numpy.cumsum(46.0 + 64.0 * numpy.exp(-short / 0.06)) / RATE
    thump = numpy.sin(2.0 * math.pi * sweep) * numpy.exp(-short / 0.2)
    thump += 0.45 * numpy.sin(4.0 * math.pi * sweep + 0.5) * numpy.exp(-short / 0.11)
    thump += 0.12 * numpy.sin(6.0 * math.pi * sweep + 1.1) * numpy.exp(-short / 0.06)
    thump *= numpy.minimum(short / 0.004, 1.0)
    air = burst(random, length, 60, 420, 0.14, attack=0.004) + 0.45 * burst(random, length, 260, 1300, 0.035,
                                                                           attack=0.003)
    shot = numpy.zeros(count)
    shot[:length] = thump + 0.7 * air
    out = shot.copy()
    # The echoes from the other side of the valley, each one later, weaker and duller.
    for delay, amount, top in ((0.58, 0.30, 480.0), (1.22, 0.13, 300.0)):
        place = int(delay * RATE)
        far = shape(shot, lambda freqs, top=top: band(freqs, None, top, 1), circular=False)
        out[place:] += amount * far[:count - place]
    rumble = noise(random, count, 40, 200, 1) * numpy.minimum(time / 0.08, 1.0) * numpy.exp(-time / 0.7)
    wet = convolve(out, room(random, 2.2, (2.2, 1.4, 0.5), early=0.12))
    return shape(out + 0.5 * wet + 0.06 * rumble, lambda freqs: band(freqs, 30.0, 2200.0, 1), circular=False)


# Name, longest length in seconds, peak in dB, tail fade in seconds, maker, comment of the provenance record.
EFFECTS = (
    ("press", 0.15, -14.0, 0.01, effect_press, "Finger tap on folded paper, for a button"),
    ("tick", 0.12, -14.0, 0.01, effect_tick, "Pencil tick, for a box or a choice"),
    ("point", 0.25, -14.0, 0.01, effect_point, "Short pencil stroke, for a point placed on the map"),
    ("lift", 1.0, -6.0, 0.15, effect_lift, "Taut steel cable twang with a wooden peg, for a planned lift"),
    ("run", 0.9, -9.0, 0.02, effect_run, "Ski edge carving in snow, for a planned run"),
    ("build", 0.8, -6.0, 0.05, effect_build, "Two hammer knocks on wood, for a planned building or snow cannons"),
    ("erase", 0.45, -11.0, 0.015, effect_erase, "Rubber on paper, to remove or undo"),
    ("refuse", 0.35, -8.0, 0.03, effect_refuse, "Dull muffled double knock, for what is not possible"),
    ("coins", 0.6, -8.0, 0.05, effect_coins, "A few coins, when money moves"),
    ("unfold", 0.8, -9.0, 0.02, effect_unfold, "Large paper map unfolded, for the town or a new map"),
    ("postcard", 0.9, -7.0, 0.15, effect_postcard, "Card slipped on a table and a small bright bell, for an event"),
    ("trouble", 1.1, -7.0, 0.2, effect_trouble, "Card slipped on a table and a low cowbell, for a trouble"),
    ("breakdown", 1.4, -6.0, 0.05, effect_breakdown, "Metal clank and a cable which slows to a stop, for a breakdown"),
    ("bell", 5.0, -8.0, 0.9, effect_bell, "One stroke of a far village church bell with its five tuned partials"),
    ("season-opens", 7.0, -6.0, 1.0, effect_season_opens,
     "Alphorn call on natural harmonics with a few cowbells, when the winter starts"),
    ("season-ends", 6.0, -6.0, 1.0, effect_season_ends, "Calm falling alphorn answer, when the winter ends"),
    ("rocket", 1.1, -13.0, 0.25, effect_rocket,
     "Soft breath of a firework rocket which rises and thins out, with a faint airy whistle"),
    ("burst", 1.9, -6.0, 0.5, effect_burst,
     "Firework which opens high over the valley, a round deep thump and its echo from the slopes"),
    ("crackle", 1.5, -9.0, 0.2, effect_crackle,
     "Gold sparks of a firework which crackle as they fall, many tiny dry pops which die out"),
    ("cheers", 2.5, -11.0, 0.6, effect_cheers,
     "Small crowd on the snow front which cheers without a word and claps with gloves, warm and far"),
    ("avalanche", 6.0, -9.0, 1.2, effect_avalanche,
     "Avalanche heard from across a valley, the far muffled crack of a slab then a low rumble which swells and dies"),
    ("blast", 2.5, -7.0, 0.7, effect_blast,
     "Small charge set off over the snow to release an avalanche, a dull distant boom and two soft echoes of the valley"),
)
# Margin kept under the longest length of an effect, for a decoder which plays the padding of the last frame.
EFFECT_MARGIN = 0.03


def make_effect(name):
    """Samples of an effect: shaped, with a soft top end, faded at its end and set to its peak."""
    _, longest, peak, tail, maker, _ = next(effect for effect in EFFECTS if effect[0] == name)
    count = int((longest - EFFECT_MARGIN) * RATE)
    out = maker(generator("effects/" + name), count)
    out = shape(out, lambda freqs: band(freqs, 20.0, 9000.0), circular=False)
    out = fade(out, 0.0003, tail)
    return [out * decibels(peak) / numpy.abs(out).max()]


# ---------------------------------------------------------------------------------------------------------------
# Ambiences
# ---------------------------------------------------------------------------------------------------------------

def ambience_wind(random, count):
    """Soft mountain wind: three bands of air whose pitch and strength wander."""
    out = 0.5 * noise(random, count, 60, 1800, 1) * (0.7 + 0.3 * slow(random, count, 0.5))
    for centre, width in ((230.0, 160.0), (470.0, 260.0), (880.0, 420.0)):
        out += wander(random, count, centre, 0.3, 0.4, width) * (0.25 + 0.75 * slow(random, count, 0.45)) * 0.7
    return out


def ambience_gale(random, count):
    """Gale: heavier air in gusts, with two whistles which howl up and down with them."""
    gust = 0.3 + 0.7 * slow(random, count, 0.55) ** 1.5
    out = noise(random, count, 50, 2600, 1) * gust + 0.6 * noise(random, count, 35, 160) * (0.5 + 0.5 * gust)
    for centre, width, amount in ((390.0, 30.0, 0.55), (640.0, 45.0, 0.4), (980.0, 300.0, 0.5)):
        out += amount * wander(random, count, centre, 0.4, 0.5, width) * (gust * slow(random, count, 0.7)) ** 1.2
    return out


def ambience_rain(random, count):
    """Rain: a steady shower, the patter on the ground and many single drops."""
    out = shape(random.standard_normal(count), lambda freqs: band(freqs, 500, 6500, 1) * (1000.0 / (freqs + 1000.0)))
    out = unit(out) * (0.88 + 0.12 * slow(random, count, 0.8))
    out += 0.35 * noise(random, count, 150, 600, 1) * (0.7 + 0.3 * slow(random, count, 3.0))
    drops = numpy.zeros(count)
    for _ in range(1100):
        length = int(0.02 * RATE)
        time = seconds(length)
        drop = numpy.exp(-time / random.uniform(0.0012, 0.004)) * numpy.sin(
            2.0 * math.pi * random.uniform(1300.0, 5200.0) * time)
        scatter(drops, int(random.integers(count)), drop * random.lognormal(-1.2, 0.6))
    return out + 0.5 * drops


def chirp(start, end, length, strength, vibrato=0.0):
    """Whistled syllable of a bird: a pure tone which glides, with a faint second harmonic."""
    count = int(length * RATE)
    place = numpy.linspace(0.0, 1.0, count)
    freq = start * (end / start) ** place * (1.0 + vibrato * numpy.sin(2.0 * math.pi * 28.0 * place * length))
    cycles = numpy.cumsum(freq) / RATE
    whistle = numpy.sin(2.0 * math.pi * cycles) + 0.12 * numpy.sin(4.0 * math.pi * cycles)
    return strength * whistle * numpy.sin(math.pi * place) ** 1.3


def ambience_birds(random, count):
    """Mild morning: three kinds of birds answer each other now and then, over quiet air."""
    birds = numpy.zeros(count)

    def sing(time, syllables):
        for offset, syllable in syllables:
            scatter(birds, int((time + offset) * RATE), syllable)

    for time, strength in ((0.4, 0.5), (3.6, 0.3), (6.7, 0.42)):
        tune = random.uniform(0.96, 1.04)
        sing(time, [(index * 0.17, chirp((4700.0 if index % 2 == 0 else 3700.0) * tune,
                                         (4300.0 if index % 2 == 0 else 3500.0) * tune, 0.11, strength))
                    for index in range(int(random.integers(4, 7)))])
    for time, strength in ((1.9, 0.38), (5.2, 0.5), (8.3, 0.25)):
        sing(time, [(index * 0.085, chirp(4300.0 - 170.0 * index, 3500.0 - 150.0 * index, 0.065,
                                          strength * (1.0 - 0.06 * index))) for index in range(8)])
    for time, strength in ((2.8, 0.3), (4.5, 0.22), (7.6, 0.33)):
        sing(time, [(0.0, chirp(2600.0, 3100.0, 0.22, strength, 0.02)), (0.3, chirp(3100.0, 2500.0, 0.3, strength, 0.03))])
    birds = birds + 1.2 * around(birds, room(random, 0.9, (0.9, 0.7, 0.4), early=0.09))
    air = noise(random, count, 150, 2500, 1) * (0.8 + 0.2 * slow(random, count, 0.6))
    leaves = noise(random, count, 1500, 6000, 1) * slow(random, count, 0.9) ** 2
    return birds + 0.035 * air + 0.012 * leaves


def ambience_crickets(random, count):
    """Summer night: four crickets near and far, each with its own pace, and a steady trill behind."""
    out = 0.02 * noise(random, count, 100, 1500, 1)
    pulse = int(0.013 * RATE)
    for carrier, chirps, pulses, strength in ((4250.0, 16, 3, 1.0), (3900.0, 13, 4, 0.5), (4600.0, 19, 3, 0.3),
                                              (4050.0, 11, 4, 0.2)):
        offset = random.uniform(0.0, 1.0)
        for index in range(chirps):
            start = (index + offset + random.normal(0.0, 0.02)) * count / chirps
            loud = strength * random.uniform(0.8, 1.0)
            for step in range(pulses):
                pip = numpy.sin(2.0 * math.pi * carrier * seconds(pulse)) * numpy.hanning(pulse)
                scatter(out, int(start + step * 0.031 * RATE), pip * loud * (0.7 + 0.15 * step))
    cycles = round(3300.0 * count / RATE)
    beats = round(46.0 * count / RATE)
    time = numpy.arange(count) / count
    trill = numpy.sin(2.0 * math.pi * cycles * time) * (0.5 - 0.5 * numpy.cos(2.0 * math.pi * beats * time)) ** 2
    return out + 0.07 * trill * (0.6 + 0.4 * slow(random, count, 0.5))


def ambience_brook(random, count):
    """Small mountain stream: running water, a low gurgle and hundreds of bubbles."""
    out = 0.5 * noise(random, count, 350, 2800, 1) * (0.85 + 0.15 * slow(random, count, 1.5))
    out += 0.35 * noise(random, count, 90, 320) * (0.6 + 0.4 * slow(random, count, 2.5))
    bubbles = numpy.zeros(count)
    for _ in range(1500):
        length = int(random.uniform(0.015, 0.06) * RATE)
        place = numpy.linspace(0.0, 1.0, length)
        freq = 420.0 * 6.0 ** random.random() * (1.0 + random.uniform(0.08, 0.4) * place)
        bubble = numpy.sin(2.0 * math.pi * numpy.cumsum(freq) / RATE) * numpy.exp(-4.0 * place) * numpy.minimum(
            place * 12.0, 1.0)
        scatter(bubbles, int(random.integers(count)), bubble * random.lognormal(-1.0, 0.6))
    return out + 0.42 * bubbles


def ambience_lifts(random, count):
    """Ropeway: the hum of the drive, the rumble of the rollers and the soft clack of the grips over the pulleys."""
    time = numpy.arange(count) / count
    out = numpy.zeros(count)
    for harmonic, amount in ((1, 1.0), (2, 0.55), (3, 0.3), (4, 0.16), (6, 0.08)):
        cycles = round(54.0 * harmonic * count / RATE)
        out += amount * numpy.sin(2.0 * math.pi * cycles * time + random.uniform(0.0, 6.28)) * (
            0.8 + 0.2 * slow(random, count, 0.8))
    out = 0.5 * out + 0.45 * wander(random, count, 270.0, 0.15, 0.6, 140.0) + 0.3 * noise(random, count, 70, 700, 1)
    grips = 6
    length = int(0.2 * RATE)
    for index in range(grips):
        start = (index + 0.3 + random.normal(0.0, 0.012)) * count / grips
        for step, strength in ((0.0, 1.0), (0.095, 0.7)):
            tuning = random.uniform(0.94, 1.06)
            clack = ring(length, ((310.0 * tuning, 1.0, 0.03), (760.0 * tuning, 0.5, 0.02), (1450.0 * tuning, 0.2, 0.01)))
            clack += 0.3 * burst(random, length, 500, 3000, 0.006)
            scatter(out, int(start + step * RATE), fade(clack, 0.001, 0.02) * strength * random.uniform(0.45, 0.6))
    return out


def ambience_skiers(random, count):
    """Slope: carved turns near and far over the air of the mountain, and faint cheerful voices without words."""
    out = 0.1 * noise(random, count, 80, 1500, 1) * (0.7 + 0.3 * slow(random, count, 0.5))
    for index in range(11):
        length = int(random.uniform(0.45, 0.95) * RATE)
        place = numpy.linspace(0.0, 1.0, length)
        near = random.uniform(0.12, 1.0) ** 1.5
        centre = (1200.0 + 1500.0 * near) * (1.0 + 0.5 * numpy.sin(math.pi * place))
        swish = gliding(random, length, centre, 1000.0 + 1000.0 * near)
        swish *= numpy.sin(math.pi * place) ** 1.6 * (0.25 + 0.75 * near)
        scatter(out, int((index + random.uniform(0.0, 0.8)) * count / 11), swish * 0.55)
    voices = numpy.zeros(count)
    for index in range(6):
        start = (index + random.uniform(0.1, 0.9)) * count / 6
        base = random.uniform(230.0, 380.0)
        for step in range(int(random.integers(1, 4))):
            length = int(random.uniform(0.16, 0.36) * RATE)
            place = numpy.linspace(0.0, 1.0, length)
            curve = base * (1.0 + 0.25 * step + 0.25 * numpy.sin(math.pi * place) * random.uniform(0.5, 1.0))
            first, second = VOWELS[int(random.integers(6))], VOWELS[int(random.integers(6))]
            scatter(voices, int(start + step * 0.3 * RATE), voice(random, curve, first, second) * random.uniform(0.4, 1.0))
    voices = around(voices, room(random, 1.2, (1.2, 0.9, 0.4), early=0.15, dry=0.02))
    return out + 0.12 * unit(shape(voices, lambda freqs: band(freqs, 250, 2200, 1)))


def ambience_crowd(random, count):
    """Village street: many voices which say no word, under them the steps of a few walkers."""
    voices = numpy.zeros(count)
    for _ in range(26):
        base = random.uniform(95.0, 250.0)
        strength = random.uniform(0.3, 1.0)
        time = random.uniform(-2.0, 1.0)
        vowel = VOWELS[int(random.integers(6))]
        while time < count / RATE:
            for _ in range(int(random.integers(3, 9))):
                length = int(random.uniform(0.11, 0.26) * RATE)
                curve = base * random.uniform(0.9, 1.25) * numpy.linspace(1.0, random.uniform(0.9, 1.15), length)
                following = VOWELS[int(random.integers(6))]
                if 0.0 <= time < count / RATE:
                    scatter(voices, int(time * RATE), voice(random, curve, vowel, following, 2.0) * strength)
                vowel = following
                time += length / RATE * random.uniform(0.75, 1.1)
            time += random.uniform(0.4, 2.0)
    voices = around(voices, room(random, 0.8, (0.8, 0.6, 0.3), early=0.05, dry=0.03))
    out = unit(shape(voices, lambda freqs: band(freqs, 180, 2600, 1)))
    out += 0.12 * noise(random, count, 100, 1200, 1)
    length = int(0.12 * RATE)
    for steps, strength in ((15, 0.9), (17, 0.6), (13, 0.4)):
        offset = random.uniform(0.0, 1.0)
        for index in range(steps):
            tuning = random.uniform(0.9, 1.1)
            step = ring(length, ((95.0 * tuning, 1.0, 0.02), (210.0 * tuning, 0.5, 0.012)))
            step += 0.35 * burst(random, length, 700, 3000, 0.012, 0.004)
            scatter(out, int((index + offset + random.normal(0.0, 0.03)) * count / steps),
                    fade(step, 0.001, 0.02) * strength * random.uniform(0.9, 1.3))
    return out


def ambience_cannons(random, count):
    """Snow cannons at night, far away: the hiss of the nozzles and the drone of the fans."""
    time = numpy.arange(count) / count
    hiss = shape(random.standard_normal(count), lambda freqs: band(freqs, 900, 5500, 1) * (1500.0 / (freqs + 1500.0)))
    out = unit(hiss) * (0.9 + 0.1 * slow(random, count, 0.6))
    fan = numpy.zeros(count)
    for harmonic, amount in ((1, 1.0), (2, 0.5), (3, 0.28), (4, 0.12)):
        cycles = round(92.0 * harmonic * count / RATE)
        fan += amount * numpy.sin(2.0 * math.pi * cycles * time + random.uniform(0.0, 6.28))
        fan += 0.8 * amount * wander(random, count, 92.0 * harmonic, 0.02, 0.5, 14.0)
    out += 0.4 * fan * (0.85 + 0.15 * slow(random, count, 0.7)) + 0.3 * noise(random, count, 60, 400, 1)
    return shape(out, lambda freqs: band(freqs, None, 4200.0, 1))


# Name, length in seconds (tenths, all different), maker, comment of the provenance record.
AMBIENCES = (
    ("wind", 9.2, ambience_wind, "Soft mountain wind"),
    ("gale", 9.7, ambience_gale, "Strong wind in howling gusts"),
    ("rain", 7.4, ambience_rain, "Rain"),
    ("birds", 9.5, ambience_birds, "A few alpine birds of a mild morning"),
    ("crickets", 7.2, ambience_crickets, "Crickets of a summer night"),
    ("brook", 7.8, ambience_brook, "Small mountain stream"),
    ("lifts", 8.4, ambience_lifts, "Hum of a ropeway and clack of its grips over the pulleys"),
    ("skiers", 9.0, ambience_skiers, "Ski edges near and far with faint cheerful voices"),
    ("crowd", 8.7, ambience_crowd, "Murmur and footsteps of a village street, without words"),
    ("cannons", 8.1, ambience_cannons, "Hiss and fans of snow cannons at night, far away"),
)


def make_ambience(name):
    """Samples of a loop: without mean, with a soft top end, at the loudness of the ambiences."""
    _, length, maker, _ = next(ambience for ambience in AMBIENCES if ambience[0] == name)
    count = round(length * RATE)
    out = maker(generator("ambience/" + name), count)
    out = shape(out - out.mean(), lambda freqs: band(freqs, 30.0, 8500.0))
    out = out * decibels(AMBIENCE_LOUDNESS - loudness([numpy.tile(out, 3)]))
    return [out * min(1.0, 0.7 / numpy.abs(out).max())]


# ---------------------------------------------------------------------------------------------------------------
# Music: the scores
# ---------------------------------------------------------------------------------------------------------------

# A section has one chord symbol or more for each bar, and a melody whose notes are name:beats ("r" a rest, "-" the
# note before held on). "lead" plays the melody, "double" adds bells above its long notes, "counter" a second
# voice in thirds or sixths under it, "echo" a short answer under its long notes, "grace" a quick note from above
# before the first note of every other bar. "guitar", "bass", "pad" and "brush" name the pattern of the
# accompaniment.

FIRST_THEME = ("a4:1 d5:1 f#5:1.5 e5:.5 | f#5:1 d5:1 b4:2 | g4:1 b4:1 d5:1.5 e5:.5 | c#5:1 e5:1 a4:2 |"
               " a4:1 d5:1 f#5:1.5 g5:.5 | b5:1 a5:.5 g5:.5 d5:2 | g5:1.5 e5:.5 c#5:1 e5:1 | d5:3 r:1")
FIRST_CHORDS = "D | Bm | G | A | D/F# | G | Em A | D"
WALTZ_THEME = ("d5:1 g5:1 b5:1 | b5:1.5 a5:.5 g5:1 | e5:1 a5:1 c6:1 | c6:1.5 b5:.5 a5:1 |"
               " b5:1 g5:.5 a5:.5 b5:1 | g5:2 e5:1 | c#5:1 e5:1 g5:1 | f#5:2 d5:1 |"
               " d5:1 g5:1 b5:1 | d6:1.5 c6:.5 b5:1 | c6:1 g5:1 e5:1 | a5:1.5 b5:.5 c6:1 |"
               " b5:1 d6:1 b5:1 | a5:1 f#5:1 a5:1 | g5:1 b5:1 d6:1 | g5:2 r:1")
WALTZ_CHORDS = "G | G | Am | D7 | G | Em | A7 | D | G | G/B | C | Am | G/D | D7 | G | G"
GREEN_THEME = ("e5:1.5 c#5:.5 e5:1 a5:1 | f#5:1.5 e5:.5 d5:2 | c#5:1 e5:.5 f#5:.5 e5:2 | d5:1.5 b4:.5 g#4:2 |"
               " e5:1.5 c#5:.5 e5:1 a5:1 | b5:1 a5:.5 f#5:.5 d5:2 | f#5:1 d5:1 b4:1 g#4:1 | a4:3 r:1")
GREEN_CHORDS = "A | D | A | E7 | A | D | Bm E7 | A"
SQUARE_THEME = ("g5:1 e5:.5 g5:.5 c6:1 g5:1 | a5:1.5 g5:.5 e5:2 | f5:1 a5:.5 c6:.5 d6:1 c6:1 | b5:1 g5:1 d5:2 |"
                " g5:1 e5:.5 g5:.5 c6:1 e6:1 | d6:.5 c6:.5 a5:1 c6:2 | f5:.5 a5:.5 d6:1 b5:.5 a5:.5 g5:.5 f5:.5 |"
                " e5:1 g5:1 c6:2")
SQUARE_CHORDS = "C | Am | F | G7 | C | Am | Dm G7 | C"

PIECES = {
    "first-tracks": {
        "comment": "Winter morning, in D major at 90 beats a minute: zither over a guitar, clear and unhurried",
        "tempo": 90.0, "beats": 4, "swing": 0.5, "key": "D", "tail": 5.0,
        "sections": (
            {"chords": "D | Asus4 A", "melody": "r:4 | r:4", "lead": "zither", "level": 0.7, "guitar": "arp"},
            {"chords": FIRST_CHORDS, "melody": FIRST_THEME, "lead": "zither", "level": 0.78, "guitar": "arp",
             "pad": "harmonium"},
            {"chords": "D | Bm | G | A | D/F# | G | Em A7 | D",
             "melody": "a4:.5 b4:.5 d5:1 f#5:1 e5:.5 d5:.5 | f#5:1 d5:.5 c#5:.5 b4:1 d5:1 |"
                       " g4:.5 a4:.5 b4:1 d5:1 e5:.5 d5:.5 | c#5:1 e5:.5 d5:.5 c#5:1 a4:1 |"
                       " a4:.5 b4:.5 d5:1 f#5:1 g5:.5 a5:.5 | b5:1 a5:.5 g5:.5 d5:1 g5:1 |"
                       " g5:.5 f#5:.5 e5:1 c#5:.5 d5:.5 e5:1 | d5:3 r:1",
             "lead": "zither", "level": 0.88, "guitar": "arp", "bass": "half", "pad": "harmonium", "double": "glock",
             "grace": True},
            {"chords": "Bm | F#m | G | D | Em | G | Asus4 A | A7",
             "melody": "b4:2 d5:1 f#5:1 | f#5:1.5 e5:.5 c#5:2 | b4:2 d5:1 g5:1 | f#5:1.5 e5:.5 d5:2 |"
                       " e5:1 g5:1 b5:1.5 a5:.5 | b5:1 g5:1 d5:2 | e5:1 d5:1 c#5:2 | e5:1 g5:1 a5:2",
             "lead": "guitar", "level": 0.7, "guitar": "sparse", "bass": "one", "pad": "harmonium",
             "echo": "zither", "double": "glock"},
            {"chords": FIRST_CHORDS, "melody": FIRST_THEME, "lead": "zither", "level": 0.95, "guitar": "arp",
             "bass": "half", "pad": "harmonium", "double": "glock", "counter": "zither"},
            {"chords": "G | D/F# | Em A7 | D", "melody": "b4:1 d5:1 g5:2 | a5:1 f#5:1 d5:2 | e5:1 g5:1 e5:1 c#5:1 | d5:4",
             "lead": "zither", "level": 0.75, "guitar": "arp", "bass": "half", "pad": "harmonium"},
        ),
    },
    "busy-slopes": {
        "comment": "Busy winter day, in G major at 132 beats a minute: a light waltz for zither, accordion and bells",
        "tempo": 132.0, "beats": 3, "swing": 0.5, "key": "G", "tail": 4.0,
        "sections": (
            {"chords": "G | G | D7 | D7", "melody": "r:3 | r:3 | r:3 | r:2 d5:.5 e5:.5", "lead": "zither", "level": 0.7,
             "guitar": "waltz", "bass": "waltz", "brush": "waltz"},
            {"chords": WALTZ_CHORDS, "melody": WALTZ_THEME, "lead": "zither", "level": 0.82, "guitar": "waltz",
             "bass": "waltz", "brush": "waltz"},
            {"chords": WALTZ_CHORDS,
             "melody": "d5:1 g5:.5 a5:.5 b5:1 | b5:.5 c6:.5 b5:.5 a5:.5 g5:1 | e5:1 a5:.5 b5:.5 c6:1 |"
                       " c6:.5 d6:.5 c6:.5 b5:.5 a5:1 | b5:1 g5:.5 a5:.5 b5:1 | g5:.5 f#5:.5 g5:1 e5:1 |"
                       " c#5:1 e5:.5 f#5:.5 g5:1 | f#5:2 d5:1 | d5:1 g5:.5 a5:.5 b5:1 | d6:1 e6:.5 d6:.5 b5:1 |"
                       " c6:1 g5:1 e5:.5 g5:.5 | a5:1.5 b5:.5 c6:1 | b5:.5 c6:.5 d6:1 b5:1 | a5:1 f#5:.5 g5:.5 a5:1 |"
                       " g5:1 b5:1 d6:1 | g5:2 r:1",
             "lead": "zither", "level": 0.9, "guitar": "waltz", "bass": "waltz", "brush": "waltz", "double": "glock",
             "pad": "accordion", "grace": True},
            {"chords": "Em | Em | B7 | B7 | Em | Em | Am | B7 | C | C | G | G | Am | Am | D7 | D7",
             "melody": "e5:2 g5:1 | b5:3 | a5:2 f#5:1 | d#5:2 b4:1 | e5:2 g5:1 | g5:1 b5:1 e6:1 | c6:2 a5:1 |"
                       " a5:1 f#5:1 d#5:1 | e5:2 g5:1 | c6:2 b5:1 | d6:2 b5:1 | g5:2 b5:1 | a5:2 c6:1 |"
                       " e6:1.5 d6:.5 c6:1 | d6:2 c6:1 | a5:2 f#5:1",
             "lead": "accordion", "level": 0.72, "guitar": "waltz", "bass": "waltz", "echo": "zither"},
            {"chords": WALTZ_CHORDS, "melody": WALTZ_THEME, "lead": "zither", "level": 0.97, "guitar": "waltz",
             "bass": "waltz", "brush": "waltz", "double": "glock", "counter": "zither", "pad": "accordion"},
            {"chords": "C | G/B | Am | D7 | G | G",
             "melody": "c6:1 g5:1 e5:1 | d6:1 b5:1 g5:1 | c6:1 a5:1 e5:1 | f#5:1 a5:1 c6:1 | b5:1 g5:1 d5:1 | g5:3",
             "lead": "zither", "level": 0.8, "guitar": "waltz", "bass": "waltz", "double": "glock", "pad": "accordion"},
        ),
    },
    "lamplight": {
        "comment": "Winter evening and night, in F major at 66 beats a minute: a music box over a harmonium",
        "tempo": 66.0, "beats": 4, "swing": 0.5, "key": "F", "tail": 6.5,
        "mix": {"pad": (-9.0, -0.2, 0.35), "lead": (0.0, 0.1, 0.4)},
        "sections": (
            {"chords": "F | C/E", "melody": "f5:1 a5:1 c6:1 a5:1 | e5:1 g5:1 c6:2", "lead": "musicbox", "level": 0.6,
             "pad": "harmonium"},
            {"chords": "F | Dm | Bb | C | F/A | Bb | Gm C | F",
             "melody": "a5:2 c6:1 f6:1 | f6:1 e6:1 d6:2 | bb5:2 d6:1 f6:1 | e6:3 c6:1 | a5:2 c6:1 f6:1 |"
                       " g6:1 f6:1 d6:2 | bb5:1 d6:1 c6:1 e6:1 | f6:3 r:1",
             "lead": "musicbox", "level": 0.75, "pad": "harmonium", "bass": "one"},
            {"chords": "Dm | Am | Bb | F/A | Gm | Dm | Bb | C7",
             "melody": "d5:2 f5:1 a5:1 | a5:1 g5:1 e5:2 | d5:2 f5:1 bb5:1 | c6:1 a5:1 f5:2 | g5:2 bb5:1 d6:1 |"
                       " f6:1.5 e6:.5 d6:2 | bb5:2 d6:2 | e6:2 c6:1 bb5:1",
             "lead": "musicbox", "level": 0.7, "pad": "harmonium", "bass": "one", "guitar": "sparse"},
            {"chords": "F | Dm | Bb | F/C | C7 | F",
             "melody": "a5:1.5 c6:.5 f6:2 | f6:1 e6:.5 d6:.5 a5:2 | bb5:1 d6:1 g6:1 f6:1 | c6:2 a5:2 |"
                       " g5:1 bb5:1 e6:2 | f6:4",
             "lead": "musicbox", "level": 0.8, "pad": "harmonium", "bass": "one", "guitar": "sparse",
             "counter": "musicbox"},
            {"chords": "Bb | Bbm6 | F", "melody": "d6:2 f6:2 | db6:2 bb5:2 | a5:4", "lead": "musicbox", "level": 0.62,
             "pad": "harmonium", "bass": "one", "guitar": "sparse"},
        ),
    },
    "green-season": {
        "comment": "Season without snow, in A major at 86 beats a minute: a lazy swung guitar with a hint of accordion",
        "tempo": 86.0, "beats": 4, "swing": 0.61, "key": "A", "tail": 5.0,
        "mix": {"pad": (-13.0, -0.3, 0.3)},
        "sections": (
            {"chords": "A | E7", "melody": "r:4 | r:4", "lead": "guitar", "level": 0.7, "guitar": "pick"},
            {"chords": GREEN_CHORDS, "melody": GREEN_THEME, "lead": "guitar", "level": 0.8, "guitar": "pick",
             "bass": "half"},
            {"chords": "A | D | A/C# | E7 | F#m | D | Bm E7 | A",
             "melody": "e5:.5 f#5:.5 e5:.5 c#5:.5 e5:1 a5:1 | f#5:1 a5:.5 f#5:.5 d5:2 | c#5:.5 d5:.5 e5:1 a5:1 e5:1 |"
                       " d5:1 b4:.5 d5:.5 g#4:2 | a5:1.5 f#5:.5 c#5:2 | d5:1 f#5:.5 a5:.5 b5:1 a5:1 |"
                       " f#5:1 d5:1 b4:.5 c#5:.5 d5:.5 b4:.5 | a4:3 r:1",
             "lead": "guitar", "level": 0.88, "guitar": "pick", "bass": "half", "pad": "accordion", "brush": "four",
             "grace": True},
            {"chords": "D | A/C# | Bm | F#m | D | A/E | B7 | E7",
             "melody": "a5:2 f#5:1 d5:1 | e5:3 c#5:1 | d5:2 f#5:1 b5:1 | a5:3 f#5:1 | f#5:2 a5:1 d6:1 |"
                       " c#6:2 a5:1 e5:1 | d#5:2 f#5:1 a5:1 | g#5:2 b4:1 d5:1",
             "lead": "accordion", "level": 0.62, "guitar": "pick", "bass": "half", "echo": "guitar"},
            {"chords": GREEN_CHORDS, "melody": GREEN_THEME, "lead": "guitar", "level": 0.92, "guitar": "pick",
             "bass": "half", "pad": "accordion", "brush": "four", "counter": "guitar"},
            {"chords": "D | E7sus4 E7 | A", "melody": "f#5:1 a5:1 d5:2 | e5:2 d5:1 b4:1 | a4:4", "lead": "guitar",
             "level": 0.72, "guitar": "pick", "bass": "half", "pad": "accordion"},
        ),
    },
    "village-square": {
        "comment": "The town, in C major at 104 beats a minute: accordion at walking tempo over a pizzicato bass",
        "tempo": 104.0, "beats": 4, "swing": 0.5, "key": "C", "tail": 4.0,
        "sections": (
            {"chords": "C | G7", "melody": "r:4 | r:4", "lead": "accordion", "level": 0.7, "guitar": "offbeat",
             "bass": "walk", "brush": "four"},
            {"chords": SQUARE_CHORDS, "melody": SQUARE_THEME, "lead": "accordion", "level": 0.8, "guitar": "offbeat",
             "bass": "walk", "brush": "four"},
            {"chords": "C | A7 | Dm | G7 | C/E | F | C/G G7 | C",
             "melody": "g5:.5 a5:.5 g5:.5 e5:.5 c6:1 g5:1 | a5:1 g5:.5 e5:.5 c#5:2 | d5:1 f5:.5 a5:.5 d6:1 c6:1 |"
                       " b5:1 d6:.5 b5:.5 g5:2 | g5:1 e5:.5 g5:.5 c6:1 e6:1 | f6:1 e6:.5 d6:.5 c6:1 a5:1 |"
                       " g5:1 c6:1 b5:.5 c6:.5 d6:1 | c6:3 r:1",
             "lead": "accordion", "level": 0.88, "guitar": "offbeat", "bass": "walk", "brush": "four",
             "double": "glock", "grace": True},
            {"chords": "Am | Em | F | C | Dm | Am | D7 | G7",
             "melody": "e5:2 a5:1 c6:1 | b5:3 g5:1 | a5:2 f5:1 a5:1 | g5:3 e5:1 | f5:2 a5:1 d6:1 | c6:2 e6:1 c6:1 |"
                       " c6:2 a5:1 f#5:1 | g5:2 b5:1 d6:1",
             "lead": "zither", "level": 0.7, "guitar": "sparse", "bass": "half", "pad": "accordion"},
            {"chords": SQUARE_CHORDS, "melody": SQUARE_THEME, "lead": "accordion", "level": 0.95, "guitar": "offbeat",
             "bass": "walk", "brush": "four", "double": "glock", "counter": "zither"},
            {"chords": "F | C/E | Dm7 G7 | C", "melody": "a5:1 c6:1 f6:2 | g5:1 c6:1 e6:2 | f6:1 d6:1 b5:1 d6:1 | c6:4",
             "lead": "accordion", "level": 0.8, "guitar": "offbeat", "bass": "walk", "double": "glock"},
        ),
    },
}

# Level in dB under the lead, place from left (-1) to right (1) and share sent to the room, for each part.
MIX = {"lead": (0.0, -0.1, 0.25), "counter": (-6.0, 0.3, 0.25), "echo": (-9.0, 0.4, 0.35), "guitar": (-6.0, 0.35, 0.16),
       "bass": (-6.5, 0.0, 0.05), "pad": (-11.0, -0.3, 0.3), "bells": (-8.0, 0.2, 0.32), "brush": (-17.0, -0.25, 0.15)}

STEPS = {"c": 0, "d": 2, "e": 4, "f": 5, "g": 7, "a": 9, "b": 11}
SIGNS = {"": 0, "#": 1, "b": -1}
QUALITIES = {None: (0, 4, 7), "m": (0, 3, 7), "7": (0, 4, 7, 10), "m7": (0, 3, 7, 10), "maj7": (0, 4, 7, 11),
             "sus4": (0, 5, 7), "7sus4": (0, 5, 7, 10), "m6": (0, 3, 7, 9), "6": (0, 4, 7, 9)}


def pitch_class(name):
    """Pitch class of a note name, from 0 for C to 11 for B."""
    return (STEPS[name[0].lower()] + SIGNS[name[1:]]) % 12


def pitch(name):
    """MIDI number of a note written as its name, an optional sharp or flat and its octave."""
    match = re.fullmatch(r"([a-g][#b]?)(\d)", name)
    if not match:
        raise ValueError("note " + name)
    return 12 * (int(match.group(2)) + 1) + STEPS[name[0]] + SIGNS[match.group(1)[1:]]


def hertz(note):
    """Frequency of a MIDI number, in equal temperament on A 440."""
    return 440.0 * 2.0 ** ((note - 69) / 12.0)


def chord(symbol):
    """Chord of a symbol: its pitch classes from the root, the class of its bass, the notes which give its colour."""
    match = re.fullmatch(r"([A-G][#b]?)(maj7|m7|m6|m|7sus4|7|sus4|6)?(?:/([A-G][#b]?))?", symbol)
    if not match:
        raise ValueError("chord " + symbol)
    root = pitch_class(match.group(1))
    classes = [(root + interval) % 12 for interval in QUALITIES[match.group(2)]]
    return {"symbol": symbol, "classes": classes, "root": root,
            "bass": pitch_class(match.group(3)) if match.group(3) else root, "needed": classes[1:2] + classes[3:4]}


def voicing(harmony, previous, low, high):
    """Three notes of a chord in a range: its third and seventh always, the smallest moves from the chord before."""
    notes = [note for note in range(low, high + 1) if note % 12 in harmony["classes"]]
    best = None
    for first in range(len(notes)):
        for second in range(first + 1, len(notes)):
            for third in range(second + 1, len(notes)):
                chosen = (notes[first], notes[second], notes[third])
                classes = {note % 12 for note in chosen}
                if len(classes) < 3 or not set(harmony["needed"]) <= classes:
                    continue
                cost = 0.3 * abs(sum(chosen) / 3.0 - (low + high) / 2.0) + 2.0 * max(chosen[2] - chosen[0] - 12, 0)
                cost += sum(4.0 for one, two in zip(chosen, chosen[1:]) if two - one < 3)
                if previous:
                    cost += sum(abs(one - two) for one, two in zip(chosen, previous))
                if best is None or cost < best[0]:
                    best = (cost, chosen)
    return best[1]


def scale(key):
    """Pitch classes of the major scale of a key."""
    return {(pitch_class(key) + step) % 12 for step in (0, 2, 4, 5, 7, 9, 11)}


def under(note, harmony, tones):
    """Second voice under a melody note: a third or a sixth below, in the chord when it can, else in the scale."""
    for interval in (3, 4, 8, 9):
        if (note - interval) % 12 in harmony["classes"]:
            return note - interval
    for interval in (3, 4):
        other = (note - interval) % 12
        if other in tones and all((other - member) % 12 not in (1, 11) for member in harmony["classes"]):
            return note - interval
    return None


def nearest(classes, goal, low=0, high=127):
    """Note of one of the pitch classes which is the nearest to a goal, within a range."""
    return min((note for note in range(low, high + 1) if note % 12 in classes), key=lambda note: abs(note - goal))


def arrange(name):
    """Turns the score of a piece into notes: (part, instrument, time, length, MIDI number, strength).

    Returns the notes, the melody notes alone with their place in beats and the chord under each, and the time at
    which the last bar ends. The time bends: phrases breathe, the end slows down, each player is a little early or
    late and no two notes have the same strength.
    """
    piece = PIECES[name]
    random = generator("music/" + name)
    per_bar = piece["beats"]
    tones = scale(piece["key"])
    bars = []
    held = None
    for index, section in enumerate(piece["sections"]):
        chords = [text.split() for text in section["chords"].split("|")]
        tunes = [text.split() for text in section["melody"].split("|")]
        if len(chords) != len(tunes):
            raise ValueError("%s: section %d has %d bars of chords and %d of melody" % (
                name, index, len(chords), len(tunes)))
        for number, (symbols, tokens) in enumerate(zip(chords, tunes)):
            spans = [(chord(symbol), place * per_bar / len(symbols), per_bar / len(symbols))
                     for place, symbol in enumerate(symbols)]
            notes = []
            place = 0.0
            for token in tokens:
                note, length = token.split(":")
                if note == "-":
                    held[2] += float(length)
                elif note != "r":
                    held = [pitch(note), place, float(length)]
                    notes.append(held)
                place += float(length)
            if abs(place - per_bar) > 1e-9:
                raise ValueError("%s: bar %d of section %d has %s beats" % (name, number + 1, index, place))
            bars.append({"section": section, "spans": spans, "notes": notes, "number": number,
                         "last": number == len(chords) - 1})
    total = len(bars) * per_bar
    lengths = numpy.full(total, 60.0 / piece["tempo"])
    lengths *= 1.0 + 0.012 * numpy.sin(numpy.arange(total) * 2.0 * math.pi / (8.0 * per_bar) + 1.0)
    for index, measure in enumerate(bars[:-2]):
        if measure["last"]:
            lengths[(index + 1) * per_bar - 2:(index + 1) * per_bar] *= (1.04, 1.09)
    lengths[-2 * per_bar:-per_bar] *= numpy.linspace(1.05, 1.35, per_bar)
    lengths[-per_bar:] *= 1.4
    clock = numpy.concatenate(((0.0,), numpy.cumsum(lengths)))
    swing = piece["swing"]

    def when(beat):
        part = beat % 1.0
        part = part * swing / 0.5 if part < 0.5 else swing + (part - 0.5) * (1.0 - swing) / 0.5
        return 0.3 + float(numpy.interp(math.floor(beat) + part, numpy.arange(total + 1), clock))

    events = []

    def add(part, instrument, beat, length, note, strength, loose=0.007, late=0.0, until=None):
        if until is not None:
            length = max(min(length, until - beat), 0.25)
        time = when(beat) + float(random.normal(0.0, loose)) + late
        events.append((part, instrument, time, when(beat + length) - when(beat), note,
                       float(numpy.clip(strength * (1.0 + random.normal(0.0, 0.05)), 0.12, 1.0))))

    def harmony_at(measure, place):
        return [span for span in measure["spans"] if span[1] <= place + 1e-9][-1][0]

    melody = []
    shapes = {"guitar": None, "pad": None}
    low = 38
    for index, measure in enumerate(bars):
        section = measure["section"]
        start = index * per_bar
        loud = section["level"]
        final = index == len(bars) - 1
        for note, place, length in measure["notes"]:
            harmony = harmony_at(measure, place)
            arc = 0.84 + 0.16 * math.sin(math.pi * ((measure["number"] % 4 + place / per_bar) / 4.0) ** 0.8)
            accent = 1.0 if place == 0 else 0.94 if place % 1.0 == 0 else 0.87
            strength = loud * arc * accent
            lead = section["lead"]
            add("lead:" + lead, lead, start + place, length * (0.92 if lead == "accordion" else 1.0), note, strength, 0.006)
            melody.append((start + place, length, note, harmony, events[-1][2], events[-1][3], lead))
            if section.get("double") and (length >= 1.0 or place == 0) and note + 12 <= 96:
                add("bells:" + section["double"], section["double"], start + place, length, note + 12, strength * 0.7)
            second = under(note, harmony, tones) if section.get("counter") and length >= 0.5 else None
            if second:
                add("counter:" + section["counter"], section["counter"], start + place, length, second, strength * 0.8)
            if section.get("grace") and place == 0 and length >= 1.0 and measure["number"] % 2 == 0:
                add("lead:" + lead, lead, start, 0.15, note + (1 if (note + 1) % 12 in tones else 2), strength * 0.55,
                    0.003, -0.075)
            if final and lead != "accordion":
                rolled = [step for step in range(note - 17, note) if step % 12 in harmony["classes"]][-4:]
                for step, answer in enumerate(rolled):
                    add("lead:" + lead, lead, start + place, length, answer, strength * 0.75,
                        late=0.07 * (step - len(rolled)))
            if section.get("echo") and place == 0 and length >= 2.0:
                for step, answer in enumerate(sorted(voicing(harmony, None, 62, 79))[::-1][:2]):
                    add("echo:" + section["echo"], section["echo"], start + length - 1.0 + 0.5 * step, 1.0, answer,
                        loud * 0.6)
        for harmony, place, length in measure["spans"]:
            for kind, bounds in (("guitar", (52, 69)), ("pad", (57, 76))):
                shapes[kind] = voicing(harmony, shapes[kind], *bounds)
            guitar, pad = shapes["guitar"], shapes["pad"]
            root = nearest((harmony["bass"],), low, 30, 48)
            low = 0.5 * root + 19.0
            fifth = nearest(((harmony["root"] + 7) % 12,), root + 2)
            third = nearest((harmony["classes"][1],), root + 2)
            thumb = root + 12 if root + 12 <= 52 else root
            following = None
            if place + length >= per_bar - 1e-9 and index + 1 < len(bars):
                following = bars[index + 1]["spans"][0][0]["bass"]
            elif place + length < per_bar - 1e-9:
                following = harmony_at(measure, place + length)["bass"]
            style = section.get("guitar")
            if final:
                for step, string_note in enumerate((thumb,) + guitar if style else ()):
                    add("guitar", "guitar", start, per_bar, string_note, loud * 0.6, late=0.05 * step)
            elif style == "arp":
                turned = measure["number"] % 4 == 3
                for step, finger in enumerate(((0, 1, 2, 3, 2, 3, 1, 2) if turned else (0, 2, 3, 2, 1, 2, 3, 2))[:int(
                        length * 2)]):
                    add("guitar", "guitar", start + place + step * 0.5, 1.5, ((thumb,) + guitar)[finger],
                        loud * (0.62 if step % 4 == 0 else 0.5 if step % 2 == 0 else 0.44), 0.009,
                        until=start + place + length)
            elif style == "waltz":
                for beat in (1, 2):
                    for step, string_note in enumerate(guitar):
                        add("guitar", "guitar", start + beat, 0.7, string_note, loud * (0.5 - 0.04 * beat), 0.006,
                            0.013 * step)
            elif style == "offbeat":
                for beat in numpy.arange(place + 0.5, place + length, 1.0):
                    for step, string_note in enumerate(guitar):
                        add("guitar", "guitar", start + float(beat), 0.4, string_note, loud * 0.46, 0.006, 0.011 * step)
            elif style == "pick":
                order = (thumb, guitar[1], guitar[2], guitar[1], guitar[0], guitar[1], guitar[2], guitar[0])
                if measure["number"] % 4 == 3:
                    order = (thumb, guitar[2], guitar[1], guitar[2], guitar[0], guitar[2], guitar[1], guitar[0])
                for step in range(int(length * 2)):
                    add("guitar", "guitar", start + place + step * 0.5, 1.4, order[step % 8 if length > 2 else step % 4],
                        loud * (0.6 if step % 4 == 0 else 0.42), 0.01, until=start + place + length)
            elif style == "sparse":
                for step, string_note in enumerate(((thumb,) + guitar)[:int(length)]):
                    add("guitar", "guitar", start + place + step, 3.0, string_note, loud * (0.55 - 0.03 * step), 0.012,
                        until=start + place + length)
            style = section.get("bass")
            if final and style:
                add("bass", "bass", start, per_bar, root, loud * 0.7, late=0.01)
            elif style == "half":
                add("bass", "bass", start + place, min(length, 2.0) * 0.95, root, loud * 0.72, late=0.008)
                if length > 2:
                    add("bass", "bass", start + place + 2, 1.7, fifth if harmony["bass"] == harmony["root"] else root,
                        loud * 0.6, late=0.008)
            elif style == "walk":
                nearing = fifth
                if following is not None:
                    goal = nearest((following,), root)
                    nearing = next((goal + step for step in (-1, -2, 1, 2) if (goal + step) % 12 in tones), goal - 1)
                for step, walked in enumerate((root, third, fifth, nearing) if length > 2 else (root, nearing)):
                    add("bass", "bass", start + place + step, 0.9, walked, loud * (0.75 if step % 2 == 0 else 0.62),
                        late=0.006)
            elif style == "waltz":
                turn = fifth if measure["number"] % 2 == 1 and harmony["bass"] == harmony["root"] else root
                add("bass", "bass", start + place, 2.4, turn, loud * 0.75, late=0.006)
            elif style == "one":
                add("bass", "bass", start + place, length * 0.95, root, loud * 0.65, late=0.012)
            if section.get("pad"):
                for held_note in pad:
                    add("pad:" + section["pad"], section["pad"], start + place, length * (1.4 if final else 0.98),
                        held_note, loud * 0.5, 0.012)
        style = section.get("brush")
        if style == "four" and not final:
            for beat in range(per_bar):
                add("brush", "brush", start + beat, 0.3, 1, loud * (0.55 if beat % 2 else 0.33), 0.006)
                if beat % 2:
                    add("brush", "brush", start + beat + 0.5, 0.2, 0, loud * 0.22, 0.006)
        elif style == "waltz" and not final:
            add("brush", "brush", start, 0.2, 0, loud * 0.45, 0.006)
            for beat in (1, 2):
                add("brush", "brush", start + beat, 0.3, 1, loud * 0.36, 0.006)
    return events, melody, when(total)


# ---------------------------------------------------------------------------------------------------------------
# Music: the players and the room
# ---------------------------------------------------------------------------------------------------------------

def play(random, instrument, note, length, strength):
    """Samples of one note of an instrument."""
    freq = hertz(note)
    if instrument == "zither":
        last = length + 0.7
        decay = min(5.0 * (330.0 / freq) ** 0.35, 7.0)
        hard = 2200.0 + 3800.0 * strength
        out = string(random, freq * 1.0003, last, decay, 0.04, hard, 0.11)
        out = out + 0.8 * string(random, freq / 1.0003, last, decay * 0.9, 0.06, hard, 0.13)
        out += 0.04 * burst(random, len(out), 2000, 8000, 0.003)
        return fade(out * strength ** 1.2, 0.0, 0.18)
    if instrument == "guitar":
        out = string(random, freq, length + 0.25, min(3.2 * (196.0 / freq) ** 0.3, 4.5), 0.07,
                     2600.0 + 3000.0 * strength, 0.2)
        out += 0.03 * burst(random, len(out), 1000, 5000, 0.005)
        return fade(out * strength ** 1.2, 0.0, 0.1)
    if instrument == "bass":
        out = string(random, freq, length * 0.95 + 0.12, 2.2, 0.2, 380.0 + 450.0 * strength, 0.28)
        return fade(out * strength, 0.002, 0.12)
    if instrument in ("glock", "musicbox"):
        return tine(random, freq, strength, instrument)
    if instrument == "brush":
        return brush(random, strength, note == 1)
    return reed(freq, length, strength, instrument)


# Resonances of the bodies: (frequency, width in octaves, gain in dB), and the frequency where the top end rolls off.
BODIES = {
    "zither": (((300.0, 0.5, 3.0), (640.0, 0.4, 2.0), (1250.0, 0.6, 2.0)), 9000.0),
    "guitar": (((105.0, 0.3, 4.0), (210.0, 0.4, 4.0), (420.0, 0.8, 2.0)), 7000.0),
    "bass": (((62.0, 0.5, 3.0), (125.0, 0.6, 4.0), (250.0, 0.8, 2.0)), 1400.0),
    "accordion": (((550.0, 1.2, 2.0),), 7000.0),
    "harmonium": (((350.0, 1.2, 2.0),), 4500.0),
    "glock": ((), 9000.0),
    "musicbox": (((1100.0, 1.0, 2.0),), 9000.0),
    "brush": ((), 7000.0),
}


def body(signal, instrument):
    """Colours a part with the resonances of the body of its instrument."""
    peaks, top = BODIES[instrument]

    def response(freqs):
        gain = numpy.zeros_like(freqs)
        for freq, width, amount in peaks:
            gain += amount * numpy.exp(-0.5 * (numpy.log2(numpy.maximum(freqs, 1.0) / freq) / width) ** 2)
        return 10.0 ** (gain / 20.0) * band(freqs, 30.0, top, 1)
    return shape(signal, response, circular=False)


def make_music(name):
    """Samples of a piece, left and right: the parts are balanced, placed in a room and set to the loudness."""
    piece = PIECES[name]
    events, _, end = arrange(name)
    count = int((end + piece["tail"]) * RATE)
    random = generator("music/" + name + "/players")
    parts = {}
    for part, instrument, time, length, note, strength in events:
        samples = play(random, instrument, note, length, strength)
        start = int(time * RATE)
        samples = samples[:count - start]
        parts.setdefault((part, instrument), numpy.zeros(count))[start:start + len(samples)] += samples
    left = numpy.zeros(count)
    right = numpy.zeros(count)
    send = numpy.zeros(count)
    for (part, instrument), samples in sorted(parts.items()):
        role = part.split(":")[0]
        gain, place, share = piece.get("mix", {}).get(role, MIX[role])
        samples = body(samples, instrument)
        samples *= decibels(-20.0 + gain - loudness([samples]))
        angle = (place + 1.0) * math.pi / 4.0
        left += math.cos(angle) * samples
        right += math.sin(angle) * samples
        send += share * samples
    walls = generator("music/room")
    out = []
    for dry in (left, right):
        mixed = dry + 0.7 * convolve(send, room(walls, 1.5, (1.3, 1.0, 0.5)))
        mixed = shape(mixed, lambda freqs: band(freqs, 35.0, 10500.0), circular=False)
        out.append(fade(mixed, 0.0, 1.5))
    for _ in range(4):
        gain = decibels(MUSIC_LOUDNESS - loudness(out))
        out = [channel * gain for channel in out]
        if max(true_peak(channel) for channel in out) <= decibels(MUSIC_PEAK - 1.2):
            break
        out = limit(out, decibels(MUSIC_PEAK - 1.8))
    return out


# ---------------------------------------------------------------------------------------------------------------
# Files
# ---------------------------------------------------------------------------------------------------------------

# Folder, bit rate, maker, comments by name.
KINDS = (
    ("effects", "64k", make_effect, {effect[0]: effect[5] for effect in EFFECTS}),
    ("ambience", "64k", make_ambience, {ambience[0]: ambience[3] + ", a seamless loop" for ambience in AMBIENCES}),
    ("music", "96k", make_music, {name: piece["comment"] for name, piece in PIECES.items()}),
)


def encode(path, channels, rate):
    """Writes channels as an MP3 file with its LAME header, without tag, date nor version."""
    samples = numpy.stack(channels, axis=1).astype("<f4").tobytes()
    command = [FFMPEG, "-hide_banner", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(RATE), "-ac",
               str(len(channels)), "-i", "pipe:0", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a",
               "+bitexact", "-codec:a", "libmp3lame", "-b:a", rate, "-joint_stereo", "1", "-id3v2_version", "0",
               "-write_id3v1", "0", "-write_xing", "1", "-f", "mp3", path]
    subprocess.run(command, input=samples, check=True)


def make(job):
    """Makes one file: a job is the folder and the name."""
    folder, name = job
    _, rate, maker, _ = next(kind for kind in KINDS if kind[0] == folder)
    encode(os.path.join(FOLDER, folder, name + ".mp3"), maker(name), rate)
    return name


def tool_version():
    """Version of FFmpeg, as its numbers."""
    text = subprocess.run([FFMPEG, "-version"], capture_output=True, text=True, check=True).stdout
    return re.search(r"ffmpeg version n?(\d+(?:\.\d+)*)", text).group(1)


def provenance():
    """Writes the provenance record of each folder."""
    tools = ["Claude", "NumPy 2.5.3", "FFmpeg " + tool_version()]
    for folder, _, _, comments in KINDS:
        files = {}
        for name, comment in comments.items():
            files[name + ".mp3"] = {
                "author": "Byron 3D Games Studio",
                "source": "generated",
                "license": "GPL-3.0-or-later",
                "tools": tools,
                "comment": comment + ", synthesised by " + SCRIPT,
            }
        record = {"format": "game.provenance", "version": 1, "files": files}
        with open(os.path.join(FOLDER, folder, "provenance.json"), "w", encoding="utf-8", newline="\n") as output:
            json.dump(record, output, indent=2, ensure_ascii=False)
            output.write("\n")


# ---------------------------------------------------------------------------------------------------------------
# Check
# ---------------------------------------------------------------------------------------------------------------

def decode(path, channels):
    """Samples of an MP3 file as FFmpeg decodes it, the delay of the encoder removed: one row for each channel."""
    command = [FFMPEG, "-hide_banner", "-loglevel", "error", "-i", path, "-f", "f32le", "-ac", str(channels), "pipe:1"]
    data = subprocess.run(command, capture_output=True, check=True).stdout
    return numpy.frombuffer(data, dtype="<f4").astype(float).reshape(-1, channels).T


def stream(path):
    """Channels and sample rate of the audio stream of a file."""
    text = subprocess.run([FFMPEG, "-hide_banner", "-i", path], capture_output=True, text=True, check=False).stderr
    match = re.search(r"Audio: mp3[^,]*, (\d+) Hz, (mono|stereo)", text)
    return (1 if match.group(2) == "mono" else 2, int(match.group(1))) if match else (0, 0)


def meter(path):
    """Integrated loudness in LUFS and true peak in dB of a file, by the EBU R 128 meter of FFmpeg."""
    command = [FFMPEG, "-hide_banner", "-nostats", "-i", path, "-af", "ebur128=peak=true", "-f", "null", "-"]
    text = subprocess.run(command, capture_output=True, text=True, check=True).stderr
    summary = text[text.rindex("Summary:"):]
    return (float(re.search(r"I:\s+(-?[\d.]+) LUFS", summary).group(1)),
            float(re.search(r"Peak:\s+(-?[\d.]+) dBFS", summary).group(1)))


def tone(samples, freq, span=60.0):
    """Offset in cents of the strongest tone of a signal from a frequency, within a span of cents."""
    size = fast(len(samples)) * 8
    spectrum = numpy.abs(numpy.fft.rfft(samples * numpy.hanning(len(samples)), size))
    low = int(freq * 2.0 ** (-span / 1200.0) * size / RATE)
    high = int(freq * 2.0 ** (span / 1200.0) * size / RATE) + 2
    peak = low + int(numpy.argmax(spectrum[low:high]))
    below, here, above = numpy.log(spectrum[peak - 1:peak + 2] + 1e-12)
    bend = below - 2.0 * here + above
    return 1200.0 * math.log2((peak + (0.5 * (below - above) / bend if bend else 0.0)) * RATE / size / freq)


def bright(samples):
    """Share of the energy of a signal above 2 kHz, in dB."""
    power = numpy.abs(numpy.fft.rfft(samples)) ** 2
    freqs = numpy.fft.rfftfreq(len(samples), 1.0 / RATE)
    return 10.0 * math.log10(max(float(power[freqs > 2000.0].sum()) / max(float(power.sum()), 1e-20), 1e-12))


def power(samples):
    """Mean power of a signal, in dB."""
    return 10.0 * math.log10(float(numpy.mean(samples ** 2)) + 1e-12)


def check_common(name, path, expected, problems):
    """Checks shared by every file: stream, clipping, mean. Returns the decoded channels."""
    channels, rate = stream(path)
    if (channels, rate) != (expected, RATE):
        problems.append("%s: %d channels at %d Hz" % (name, channels, rate))
    samples = decode(path, expected)
    if numpy.abs(samples).max() >= 0.999:
        problems.append(name + ": clipped")
    if abs(float(samples.mean())) > 0.002:
        problems.append("%s: mean of %.4f" % (name, samples.mean()))
    return samples


def check_effect(name):
    """Measures an effect: length, peak, start within 5 ms, silent end."""
    _, longest, peak, _, _, _ = next(effect for effect in EFFECTS if effect[0] == name)
    path = os.path.join(FOLDER, "effects", name + ".mp3")
    problems = []
    samples = check_common(name, path, 1, problems)[0]
    length = len(samples) / RATE
    top = float(numpy.abs(samples).max())
    start = int(numpy.argmax(numpy.abs(samples) > top * decibels(-30.0))) / RATE
    end = level(numpy.abs(samples[-int(0.001 * RATE):]).max() / top)
    if length > longest:
        problems.append("%s: %.3f s, over %.2f s" % (name, length, longest))
    if not peak - 2.5 <= level(top) <= peak + 1.5:
        problems.append("%s: peak of %.1f dB, not about %.0f dB" % (name, level(top), peak))
    if start > 0.005:
        problems.append("%s: starts after %.1f ms" % (name, start * 1000.0))
    if end > -34.0:
        problems.append("%s: ends at %.0f dB under its peak, a click" % (name, end))
    if name == "bell":
        for ratio, _, _ in BELL_PARTIALS[:5]:
            offset = tone(samples[int(0.3 * RATE):int(2.3 * RATE)], BELL_PRIME * ratio, 40.0)
            if abs(offset) > 6.0:
                problems.append("%s: partial %.3f is %.1f cents off" % (name, ratio, offset))
    line = "%-14s %6.3f s %8d bytes  peak %6.1f dB  start %4.1f ms  end %4.0f dB  bright %5.1f dB" % (
        name, length, os.path.getsize(path), level(top), start * 1000.0, end, bright(samples))
    return "effects", line, problems, {}


def check_ambience(name):
    """Measures a loop: length, loudness, and its joint against the rest of the file."""
    _, expected, _, _ = next(ambience for ambience in AMBIENCES if ambience[0] == name)
    path = os.path.join(FOLDER, "ambience", name + ".mp3")
    problems = []
    samples = check_common(name, path, 1, problems)[0]
    length = len(samples) / RATE
    loud, peak = meter(path)
    if len(samples) != round(expected * RATE):
        problems.append("%s: %d samples decoded, not %d: the loop has a gap" % (
            name, len(samples), round(expected * RATE)))
    if not 7.0 <= length <= 9.9:
        problems.append("%s: %.3f s, outside 7 to 9.9 s" % (name, length))
    if abs(loud - AMBIENCE_LOUDNESS) > 1.5:
        problems.append("%s: %.1f LUFS, not about %.0f" % (name, loud, AMBIENCE_LOUDNESS))
    jump = abs(samples[0] - samples[-1]) / float(numpy.percentile(numpy.abs(numpy.diff(samples)), 99.9))
    bend = max(abs(samples[1] - 2.0 * samples[0] + samples[-1]), abs(samples[0] - 2.0 * samples[-1] + samples[-2]))
    bend /= float(numpy.percentile(numpy.abs(numpy.diff(samples, 2)), 99.9))
    window = int(0.02 * RATE)
    energy = 10.0 * numpy.log10(numpy.mean(samples[:len(samples) // window * window].reshape(-1, window) ** 2, axis=1)
                                + 1e-12)
    allowed = max(float(numpy.percentile(numpy.abs(numpy.diff(energy)), 99.0)), 1.5)
    joint = abs(power(samples[:window]) - power(samples[-window:]))
    if jump > 1.0:
        problems.append("%s: jump of the samples at the joint, %.2f times the largest usual step" % (name, jump))
    if bend > 1.5:
        problems.append("%s: kink at the joint, %.2f times the largest usual one" % (name, bend))
    if joint > allowed:
        problems.append("%s: energy jumps by %.1f dB at the joint, %.1f dB elsewhere" % (name, joint, allowed))
    line = ("%-14s %6.3f s %8d bytes  %6.1f LUFS  peak %6.1f dB  joint: step %4.2f  kink %4.2f  energy %3.1f dB"
            " (usual %3.1f)  bright %5.1f dB") % (
                name, length, os.path.getsize(path), loud, peak, jump, bend, joint, allowed, bright(samples))
    return "ambience", line, problems, {"length": round(length, 3)}


def check_score(name, events, melody, problems):
    """Checks the harmony of a score: chord notes on the first beats, no long note a semitone from the chord,
    and how often two notes a semitone apart, in any octave, sound together."""
    per_bar = PIECES[name]["beats"]
    first = [note % 12 in harmony["classes"] for beat, _, note, harmony, _, _, _ in melody if beat % per_bar == 0]
    harsh = [beat for beat, length, note, harmony, _, _, _ in melody
             if length >= 1.5 and note % 12 not in harmony["classes"]
             and any((note - member) % 12 in (1, 11) for member in harmony["classes"])]
    inside = sum(length for _, length, note, harmony, _, _, _ in melody if note % 12 in harmony["classes"]) / sum(
        length for _, length, _, _, _, _, _ in melody)
    share = sum(first) / len(first)
    sounding = [(time, time + span, note % 12) for part, _, time, span, note, _ in events if part != "brush"]
    last = max(stop for _, stop, _ in sounding)
    rough = 0
    slices = numpy.arange(0.5, last, 0.1)
    for moment in slices:
        classes = {note for begin, stop, note in sounding if begin <= moment < stop}
        rough += any((note + 1) % 12 in classes for note in classes)
    rough /= len(slices)
    if rough > 0.1:
        problems.append("%s: two notes a semitone apart sound together %.0f %% of the time" % (name, rough * 100.0))
    if harsh:
        problems.append("%s: long melody notes a semitone from the chord at beats %s" % (name, harsh))
    if share < 0.8 or inside < 0.75:
        problems.append("%s: melody outside the harmony (%.0f %% of the first beats, %.0f %% of the time)" % (
            name, share * 100.0, inside * 100.0))
    return share, inside, rough


def check_music(name):
    """Measures a piece: length, loudness, true peak, tuning of its melody, silences and dull passages."""
    path = os.path.join(FOLDER, "music", name + ".mp3")
    problems = []
    samples = check_common(name, path, 2, problems)
    mono = samples.mean(axis=0)
    length = len(mono) / RATE
    loud, peak = meter(path)
    if not 80.0 <= length <= 120.0:
        problems.append("%s: %.1f s, outside 80 to 120 s" % (name, length))
    if abs(loud - MUSIC_LOUDNESS) > 1.0:
        problems.append("%s: %.1f LUFS, not about %.0f" % (name, loud, MUSIC_LOUDNESS))
    if peak > MUSIC_PEAK:
        problems.append("%s: true peak of %.1f dB, over %.0f dB" % (name, peak, MUSIC_PEAK))
    events, melody, end = arrange(name)
    share, inside, rough = check_score(name, events, melody, problems)
    offsets = []
    for _, _, note, _, time, span, _ in melody:
        if span >= 0.45:
            heard = mono[int((time + 0.07) * RATE):int((time + min(span, 0.7)) * RATE)]
            offsets.append(abs(tone(heard, hertz(note), 45.0)))
    median = float(numpy.median(offsets))
    most = float(numpy.percentile(offsets, 90.0))
    if median > 5.0 or most > 15.0:
        problems.append("%s: melody out of tune, median %.1f cents, nine in ten within %.1f" % (name, median, most))
    window = int(2.0 * RATE)
    whole = power(mono[:int(end * RATE)])
    balance = bright(mono[:int(end * RATE)])
    lowest = 0.0
    dullest = 0.0
    for start in range(int(1.0 * RATE), int((end - 4.0) * RATE) - window, RATE):
        lowest = min(lowest, power(mono[start:start + window]) - whole)
        dullest = min(dullest, bright(mono[start:start + window]) - balance)
    if lowest < -12.0:
        problems.append("%s: a passage of 2 s is %.1f dB under the piece, nearly empty" % (name, lowest))
    if dullest < -12.0:
        problems.append("%s: a passage of 2 s is %.1f dB duller than the piece" % (name, dullest))
    tail = level(numpy.abs(mono[-int(0.05 * RATE):]).max() / numpy.abs(mono).max())
    if tail > -40.0:
        problems.append("%s: ends at %.0f dB under its peak, cut" % (name, tail))
    side = power(samples[0] - samples[1]) - power(samples[0] + samples[1])
    line = ("%-14s %6.1f s %8d bytes  %6.1f LUFS  true peak %5.1f dB  tuning %3.1f/%4.1f cents  quietest 2 s %5.1f dB"
            "  dullest %5.1f dB  bright %5.1f dB  side %5.1f dB  chord notes %3.0f %%/%3.0f %%  semitones %2.0f %%") % (
                name, length, os.path.getsize(path), loud, peak, median, most, lowest, dullest, balance, side,
                share * 100.0, inside * 100.0, rough * 100.0)
    return "music", line, problems, {"bright": balance, "bytes": os.path.getsize(path)}


def check_strings(problems):
    """Checks the tuning of the plucked strings against the notes asked, over their whole range."""
    random = generator("check/strings")
    worst = 0.0
    for instrument, notes in (("bass", (28, 33, 40, 47)), ("guitar", (40, 52, 59, 64, 69, 76)),
                              ("zither", (57, 62, 69, 74, 81, 88, 93))):
        for note in notes:
            samples = play(random, instrument, note, 1.2, 0.7)
            offset = tone(samples[int(0.1 * RATE):int(1.1 * RATE)], hertz(note), 40.0)
            worst = max(worst, abs(offset))
            if abs(offset) > 2.0:
                problems.append("%s: note %d is %.1f cents off" % (instrument, note, offset))
    return worst


def run_check(job):
    """Runs the check of one file: a job is the folder and the name."""
    folder, name = job
    if not os.path.exists(os.path.join(FOLDER, folder, name + ".mp3")):
        return folder, "%-14s missing" % name, [name + ": missing from " + folder], {}
    return {"effects": check_effect, "ambience": check_ambience, "music": check_music}[folder](name)


def check(jobs, complete):
    """Measures the files, prints one line for each and the rules which are broken."""
    problems = []
    with multiprocessing.get_context("fork").Pool(PROCESSES) as pool:
        results = pool.map(run_check, jobs, 1)
    folder = None
    for kind, line, found, _ in results:
        if kind != folder:
            folder = kind
            print(folder + "/")
        print("  " + line)
        problems += found
    print("strings: worst tuning %.2f cents" % check_strings(problems))
    lengths = [facts["length"] for kind, _, _, facts in results if kind == "ambience" and "length" in facts]
    if len(set(lengths)) != len(lengths):
        problems.append("ambience: two loops have the same length")
    music = [facts for kind, _, _, facts in results if kind == "music" and "bright" in facts]
    if music:
        spread = max(facts["bright"] for facts in music) - min(facts["bright"] for facts in music)
        size = sum(facts["bytes"] for facts in music)
        print("music: brightness within %.1f dB, %d bytes together" % (spread, size))
        if spread > 12.0:
            problems.append("music: the brightness of the pieces differs by %.1f dB" % spread)
        if size >= MUSIC_BYTES:
            problems.append("music: %d bytes together, over %d" % (size, MUSIC_BYTES))
    if complete:
        for kind, _, _, comments in KINDS:
            path = os.path.join(FOLDER, kind, "provenance.json")
            listed = set()
            if os.path.exists(path):
                with open(path, encoding="utf-8") as record:
                    listed = set(json.load(record)["files"])
            if listed != {name + ".mp3" for name in comments}:
                problems.append(kind + ": provenance.json does not list the files")
    for problem in problems:
        print("PROBLEM " + problem)
    print("%d problem(s). Nobody listened to these files: these are measures only." % len(problems))
    return 1 if problems else 0


def main():
    """Writes every sound and the provenance records, or checks the files which are there."""
    arguments = sys.argv[1:]
    only = None
    checking = False
    while arguments:
        option = arguments.pop(0)
        if option == "--only" and arguments:
            only = arguments.pop(0).split(",")
        elif option == "--check":
            checking = True
        else:
            print(__doc__)
            return 2
    jobs = [(folder, name) for folder, _, _, comments in KINDS for name in comments if only is None or name in only]
    if only is not None and len(jobs) != len(set(only)):
        print("unknown name in " + ",".join(only))
        return 2
    if checking:
        return check(jobs, only is None)
    for folder, _, _, _ in KINDS:
        os.makedirs(os.path.join(FOLDER, folder), exist_ok=True)
    jobs.sort(key=lambda job: [kind[0] for kind in KINDS].index(job[0]), reverse=True)
    with multiprocessing.get_context("fork").Pool(PROCESSES) as pool:
        pool.map(make, jobs, 1)
    if only is None:
        provenance()
    return 0


if __name__ == "__main__":
    sys.exit(main())
