import type { SelfFoundData } from '../api/types';

export const EMPTY_SELF_FOUND: SelfFoundData = { orgName: '', position: '', address: '', contact: '' };

const FIELDS: { name: keyof SelfFoundData; label: string; maxLength: number }[] = [
  { name: 'orgName', label: 'Organization', maxLength: 200 },
  { name: 'position', label: 'Position', maxLength: 160 },
  { name: 'address', label: 'Address', maxLength: 300 },
  { name: 'contact', label: 'Contact', maxLength: 255 },
];

interface Props {
  value: SelfFoundData;
  onChange: (value: SelfFoundData) => void;
}

export function SelfFoundFields({ value, onChange }: Props) {
  return FIELDS.map(({ name, label, maxLength }) => (
    <label key={name}>
      {label}
      <input
        value={value[name]}
        maxLength={maxLength}
        required
        onChange={(e) => onChange({ ...value, [name]: e.target.value })}
      />
    </label>
  ));
}
