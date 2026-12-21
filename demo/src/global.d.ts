/** What overlay.js adds to every page of the recording. */
interface Window {
  __demo: {
    setClean(clean: boolean): void;
    caption(text: string): void;
    startTimer(label: string): void;
    stopTimer(): void;
  };
}
