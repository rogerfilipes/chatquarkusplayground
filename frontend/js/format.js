
export const time = (iso) => iso ? new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '';



export const tick = (status) =>
  ({ sending: '…', sent: '✓', delivered: '✓✓', read: '✓✓ read' }[status] || '');

export const initials = (name) =>
  (name || '?').trim().split(/\s+/).slice(0, 2).map(w => w[0]).join('').toUpperCase();

export function avatarColor(id) {
  let h = 0;
  for (const ch of (id || '')) h = (h * 31 + ch.charCodeAt(0)) % 360;
  return `hsl(${h}, 55%, 45%)`; //hue, saturation, light
}

const STATUS = {
  ONLINE:  { color: 'success',   label: 'online' },

  AWAY:    { color: 'warning',   label: 'away' },
  BUSY:    { color: 'danger',    label: 'busy' },
  OFFLINE: { color: 'secondary', label: 'offline' },
};

export const statusColor = (s) => (STATUS[s] || STATUS.OFFLINE).color;

export const statusLabel = (s) => (STATUS[s] || STATUS.OFFLINE).label;
