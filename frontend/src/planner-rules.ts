export function isShowDurationValid(value: string): boolean {
  const duration = value.trim();
  if (!/^\d+$/.test(duration)) return false;
  const minutes = Number(duration);
  return Number.isSafeInteger(minutes) && minutes >= 60 && minutes <= 180;
}

export function reorderItem<T>(items: T[], index: number, direction: -1 | 1): T[] {
  const target = index + direction;
  if (index < 0 || target < 0 || target >= items.length) return items;
  const reordered = [...items];
  [reordered[index], reordered[target]] = [reordered[target], reordered[index]];
  return reordered;
}

export function assignedSet(currentSet: number, includeBreak: boolean, setCount: 2 | 3): number {
  if (!includeBreak) return 1;
  return Math.min(Math.max(1, currentSet), setCount);
}

export function limitSet(currentSet: number, setCount: 1 | 2 | 3): number {
  return Math.min(Math.max(1, currentSet), setCount);
}

export function getStagesForSet(setNumber: number, setCount: 1 | 2 | 3): number[] {
  if (setCount === 1) return [0, 1, 4];
  if (setNumber === 1) return [0, 1, 2];
  if (setNumber === setCount) return [3, 1, 4];
  return [3, 1, 2];
}
