import type { SelfFoundData } from '../api/types';

export const EMPTY_SELF_FOUND: SelfFoundData = { orgName: '', position: '', address: '', contact: '' };

const FIELDS: { name: keyof SelfFoundData; label: string; maxLength: number }[] = [
  { name: 'orgName', label: 'Tên đơn vị', maxLength: 200 },
  { name: 'position', label: 'Vị trí thực tập', maxLength: 160 },
  { name: 'address', label: 'Địa chỉ', maxLength: 300 },
  { name: 'contact', label: 'Thông tin liên hệ', maxLength: 255 },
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
