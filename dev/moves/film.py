"""Cut filmed frames to a 60 fps clip in real speed: film.py <frames dir> <out.mp4>. Uses frames/<name>/stamps.txt (ticks)."""
import bisect, os, subprocess, sys, tempfile

frames, out = sys.argv[1], sys.argv[2]
stamps = [float(x) for x in open(os.path.join(frames, 'stamps.txt')).read().split()]
files = sorted(f for f in os.listdir(frames) if f.endswith('.png'))
n = min(len(stamps), len(files))
stamps, files = stamps[:n], files[:n]
pick, t = [], stamps[0]
while t <= stamps[-1]:
    i = min(bisect.bisect_left(stamps, t), n - 1)
    if i and t - stamps[i - 1] < stamps[i] - t:
        i -= 1
    pick.append(files[i])
    t += 20 / 60
with tempfile.TemporaryDirectory() as tmp:
    for k, f in enumerate(pick):
        os.symlink(os.path.abspath(os.path.join(frames, f)), os.path.join(tmp, f'{k:05d}.png'))
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', '60', '-i', os.path.join(tmp, '%05d.png'),
                    '-vf', 'scale=trunc(iw/2)*2:trunc(ih/2)*2', '-c:v', 'libx264', '-crf', '12', '-pix_fmt', 'yuv420p', out], check=True)
gaps = [b - a for a, b in zip(stamps, stamps[1:])]
print(f'{len(pick)} frames, {len(pick)/60:.2f} s, from {n} shots, widest gap {max(gaps)/20*1000:.0f} ms of game time')
