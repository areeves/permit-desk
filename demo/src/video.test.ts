import assert from 'node:assert/strict';
import { describe, it } from 'node:test';
import { filterGraph, outputMs, planCuts, webvtt } from './video.js';

describe('planCuts', () => {
  it('leaves a short wait alone', () => {
    assert.deepEqual(planCuts([{ fromMs: 1000, toMs: 4000 }], 4), []);
  });

  it('speeds a long wait up until it lasts the target, after a short real-time lead', () => {
    const [cut] = planCuts([{ fromMs: 10_000, toMs: 40_000 }], 4);
    assert.equal(cut.fromMs, 10_600);
    assert.equal(cut.toMs, 40_000);
    assert.equal((cut.toMs - cut.fromMs) / cut.factor, 4000);
  });
});

describe('outputMs', () => {
  const cuts = [{ fromMs: 10_000, toMs: 30_000, factor: 10 }];

  it('is unchanged before a cut', () => {
    assert.equal(outputMs(5000, cuts), 5000);
  });

  it('moves through a cut at its speed', () => {
    assert.equal(outputMs(20_000, cuts), 11_000);
  });

  it('is earlier by what the cut saved after it', () => {
    assert.equal(outputMs(50_000, cuts), 50_000 - 18_000);
  });
});

describe('filterGraph', () => {
  it('plays the whole recording when there is nothing to cut', () => {
    assert.match(
      filterGraph([]),
      /^\[0:v\]trim=start=0,setpts=\(PTS-STARTPTS\)\/1\[p0\];\[p0\]concat=n=1/,
    );
  });

  it('joins a piece before, inside and after a cut', () => {
    const graph = filterGraph([{ fromMs: 10_000, toMs: 30_000, factor: 5 }]);
    assert.match(graph, /concat=n=3/);
    assert.match(graph, /trim=start=10:end=30,setpts=\(PTS-STARTPTS\)\/5\[p1\]/);
  });
});

describe('webvtt', () => {
  it('times each caption for the cut video and ends the last one at the end', () => {
    const cuts = [{ fromMs: 10_000, toMs: 30_000, factor: 10 }];
    const text = webvtt(
      [
        { atMs: 0, text: 'First' },
        { atMs: 20_000, text: 'Second' },
      ],
      cuts,
      50_000,
    );
    assert.equal(
      text,
      [
        'WEBVTT',
        '',
        '00:00:00.000 --> 00:00:11.000',
        'First',
        '',
        '00:00:11.000 --> 00:00:32.000',
        'Second',
        '',
      ].join('\n'),
    );
  });
});
