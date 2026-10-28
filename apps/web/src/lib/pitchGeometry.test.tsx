import { render } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { Pitch } from '@/components/pitch/Pitch';
import { SVG_HEIGHT, SVG_WIDTH, toSvg } from '@/lib/pitchGeometry';
import { sampleView } from '@/test/fixtureView';

describe('pitch geometry', () => {
  it('draws BLUE attacking right with its left flank on top, and RED rotated', () => {
    const view = sampleView();
    const blueLeftBack = toSvg(view.players[1].x, view.players[1].y);
    const redLeftBack = toSvg(view.players[12].x, view.players[12].y);
    const redKeeper = toSvg(view.players[11].x, view.players[11].y);

    expect(blueLeftBack.cx).toBeLessThan(SVG_WIDTH / 2);
    expect(blueLeftBack.cy).toBeLessThan(SVG_HEIGHT / 2);
    expect(redLeftBack.cx).toBeGreaterThan(SVG_WIDTH / 2);
    expect(redLeftBack.cy).toBeGreaterThan(SVG_HEIGHT / 2);
    expect(redKeeper.cx).toBeCloseTo(SVG_WIDTH - toSvg(550, 0).cx);
  });

  it('renders exactly one dot per footballer at its authoritative position', () => {
    const view = sampleView();
    const { container } = render(<Pitch view={view} />);
    const dots = [...container.querySelectorAll('g[transform]')].filter((g) => g.querySelector('circle[r="15"]'));
    expect(dots).toHaveLength(22);
    view.players.forEach((p, i) => {
      const { cx, cy } = toSvg(p.x, p.y);
      const [x, y] = /translate\(([-\d.]+) ([-\d.]+)\)/.exec(dots[i].getAttribute('transform') ?? '')!.slice(1).map(Number);
      expect(x).toBeCloseTo(cx);
      expect(y).toBeCloseTo(cy);
    });
  });
});
