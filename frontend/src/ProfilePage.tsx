import { useState } from "react";
import type { FormEvent } from "react";
import { messageFor } from "./accountApi";
import type { SessionAccount } from "./accountApi";
import { LoadNotice, useLoad } from "./loadState";
import { listAddresses, removeAddress, renameProfile, saveAddress } from "./memberApi";
import type { Address, AddressFields } from "./memberApi";

const addressFields = [
  { name: "recipientName", label: "Recipient name", type: "text", autocomplete: "shipping name", max: 100 },
  { name: "phoneNumber", label: "Phone number", type: "tel", autocomplete: "shipping tel", max: 32 },
  { name: "streetAddress", label: "Street address", type: "text", autocomplete: "shipping address-line1", max: 255 },
  { name: "city", label: "City", type: "text", autocomplete: "shipping address-level2", max: 100 },
  { name: "postalCode", label: "Postal code (optional)", type: "text", autocomplete: "shipping postal-code", max: 20 },
] as const;

export function AddressForm({ address, onSave, onCancel }: {
  address?: Address;
  onSave: (fields: AddressFields, id?: string) => Promise<void>;
  onCancel: () => void;
}) {
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const fields = {
      recipientName: String(form.get("recipientName")).trim(),
      phoneNumber: String(form.get("phoneNumber")).trim(),
      streetAddress: String(form.get("streetAddress")).trim(),
      city: String(form.get("city")).trim(),
      postalCode: String(form.get("postalCode")).trim() || null,
    };
    setError("");
    setPending(true);
    try {
      await onSave(fields, address?.id);
    } catch (failure) {
      setError(messageFor(failure));
    } finally {
      setPending(false);
    }
  }

  return (
    <form className="address-form" aria-label={address ? "Edit address" : "Add address"} onSubmit={submit}>
      <div className="field-grid">
        {addressFields.map(field => (
          <label key={field.name}>
            {field.label}
            <input name={field.name} type={field.type} maxLength={field.max} autoComplete={field.autocomplete}
              defaultValue={address?.[field.name] ?? ""} required={field.name !== "postalCode"} disabled={pending} />
          </label>
        ))}
      </div>
      {error && <p className="form-error" role="alert">{error}</p>}
      <div className="actions">
        <button type="submit" disabled={pending}>Save address</button>
        <button className="secondary-button" type="button" disabled={pending} onClick={onCancel}>Cancel</button>
      </div>
    </form>
  );
}

export default function ProfilePage({ account, onProfile }: {
  account: SessionAccount;
  onProfile: (account: SessionAccount) => void;
}) {
  const addresses = useLoad(listAddresses);
  const [name, setName] = useState(account.displayName);
  const [savingName, setSavingName] = useState(false);
  const [nameError, setNameError] = useState("");
  const [nameStatus, setNameStatus] = useState("");
  const [editing, setEditing] = useState<string | null>(null);
  const [removing, setRemoving] = useState<string | null>(null);
  const [addressError, setAddressError] = useState("");
  const [addressStatus, setAddressStatus] = useState("");

  async function updateName(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSavingName(true);
    setNameError("");
    setNameStatus("");
    try {
      const updated = await renameProfile(name.trim());
      onProfile(updated);
      setName(updated.displayName);
      setNameStatus("Name saved.");
    } catch (error) {
      setNameError(messageFor(error));
    } finally {
      setSavingName(false);
    }
  }

  async function updateAddress(fields: AddressFields, id?: string) {
    const saved = await saveAddress(fields, id);
    addresses.setData(list => id ? list?.map(address => address.id === id ? saved : address) : [...(list ?? []), saved]);
    setEditing(null);
    setAddressStatus(id ? "Address updated." : "Address added.");
  }

  async function deleteAddress(id: string) {
    setRemoving(id);
    setAddressError("");
    setAddressStatus("");
    try {
      await removeAddress(id);
      addresses.setData(list => list?.filter(address => address.id !== id));
      setAddressStatus("Address removed.");
    } catch (error) {
      setAddressError(messageFor(error));
    } finally {
      setRemoving(null);
    }
  }

  return (
    <div className="feature-page">
      <h1>Profile</h1>
      <section className="panel" aria-labelledby="profile-details">
        <h2 id="profile-details">Account details</h2>
        <p className="muted">{account.email}</p>
        <form onSubmit={updateName} className="inline-form">
          <label>
            Display name
            <input name="displayName" autoComplete="name" maxLength={100} value={name} required
              onChange={event => { setName(event.target.value); setNameStatus(""); }} />
          </label>
          <button type="submit" disabled={savingName || !name.trim() || name.trim() === account.displayName}>Save name</button>
        </form>
        {nameError && <p className="form-error panel-message" role="alert">{nameError}</p>}
        {nameStatus && <p className="panel-message" role="status">{nameStatus}</p>}
      </section>

      <section className="panel" aria-labelledby="saved-addresses">
        <div className="section-heading">
          <h2 id="saved-addresses">Saved addresses</h2>
          {addresses.data && editing === null && <button type="button" disabled={removing !== null}
            onClick={() => { setEditing("new"); setAddressError(""); setAddressStatus(""); }}>Add address</button>}
        </div>
        {addresses.data === undefined ? (
          <LoadNotice error={addresses.error} retry={addresses.retry}>Loading addresses...</LoadNotice>
        ) : (
          <>
            {addresses.data.length === 0 && editing === null && <p className="muted">You have no saved addresses.</p>}
            {editing === "new" && <AddressForm key="new" onSave={updateAddress} onCancel={() => setEditing(null)} />}
            <ul className="record-list">
              {addresses.data.map(address => (
                <li key={address.id}>
                  {editing === address.id ? (
                    <AddressForm address={address} onSave={updateAddress} onCancel={() => setEditing(null)} />
                  ) : (
                    <div className="record-row">
                      <div>
                        <strong>{address.recipientName}</strong>
                        <p>{address.streetAddress}, {address.city}{address.postalCode ? ` ${address.postalCode}` : ""}</p>
                        <p className="muted">{address.phoneNumber}</p>
                      </div>
                      <div className="actions">
                        <button className="secondary-button" type="button" disabled={editing !== null || removing !== null}
                          onClick={() => { setEditing(address.id); setAddressError(""); setAddressStatus(""); }}>Edit</button>
                        <button className="danger-button" type="button" disabled={editing !== null || removing !== null}
                          aria-label={`Remove address for ${address.recipientName} at ${address.streetAddress}`}
                          onClick={() => deleteAddress(address.id)}>Remove</button>
                      </div>
                    </div>
                  )}
                </li>
              ))}
            </ul>
          </>
        )}
        {addressError && <p className="form-error panel-message" role="alert">{addressError}</p>}
        {addressStatus && <p className="panel-message" role="status">{addressStatus}</p>}
      </section>
    </div>
  );
}
