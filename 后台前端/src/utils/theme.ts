// src/utils/theme.ts
export function toggleThemeWithAnimation(event: MouseEvent, toggleFn: () => void) {
    // 检查浏览器是否支持 View Transitions API
    if (!document.startViewTransition) {
        toggleFn();
        return;
    }

    const x = event.clientX;
    const y = event.clientY;
    const endRadius = Math.hypot(
        Math.max(x, innerWidth - x),
        Math.max(y, innerHeight - y)
    );

    const transition = document.startViewTransition(() => {
        toggleFn();
    });

    transition.ready.then(() => {
        const clipPath = [
            `circle(0px at ${x}px ${y}px)`,
            `circle(${endRadius}px at ${x}px ${y}px)`,
        ];
        document.documentElement.animate(
            {
                clipPath: Array.from(document.documentElement.classList).includes('dark')
                    ? [...clipPath].reverse()
                    : clipPath,
            },
            {
                duration: 500,
                easing: 'cubic-bezier(0.4, 0, 0.2, 1)',
                pseudoElement: '::view-transition-new(root)',
            }
        );
    });
}