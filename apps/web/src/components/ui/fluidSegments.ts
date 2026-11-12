/**
 * Segmented controls whose labels are translated, and so can be several times longer than in English. Chakra's
 * recipe sizes the control to its labels (`min-width: max-content`), which pushes a phone page sideways. With these
 * props the control is never wider than its container: on phones it takes the full width, and a long label wraps
 * inside its segment. Each segment starts from its label's width, so on a wide screen no label wraps just because a
 * neighbour is longer.
 */
export function fluidSegments(size: 'xs' | 'sm') {
  return {
    minW: '0',
    maxW: 'full',
    w: { base: 'full', sm: 'auto' },
    css: {
      '& [data-part=item]': {
        flex: '1 1 auto',
        minW: '0',
        height: 'auto',
        minHeight: size === 'xs' ? '6' : '8',
        py: '1',
        lineHeight: '1.25',
      },
    },
  } as const;
}
