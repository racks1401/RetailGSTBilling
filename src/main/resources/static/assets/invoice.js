const builder = document.querySelector('#builder');
const lines = document.querySelector('#lines');
const blankLine = lines.firstElementChild.cloneNode(true);

function hundredths(value) {
    const [whole, fraction = ''] = (value || '0').split('.');
    return BigInt(whole || '0') * 100n + BigInt(fraction.padEnd(2, '0').slice(0, 2));
}

function money(paise) {
    if (paise < 0n) return '-' + money(-paise);
    return '₹' + (paise / 100n).toString() + '.' + (paise % 100n).toString().padStart(2, '0');
}

function refresh() {
    const customer = document.querySelector('#customer').selectedOptions[0];
    const intra = customer?.dataset.state === builder.dataset.state;
    const totals = {subtotal: 0n, cgst: 0n, sgst: 0n, igst: 0n, total: 0n};
    for (const row of lines.children) {
        const product = row.querySelector('select').selectedOptions[0];
        const quantity = row.querySelector('[name=quantity]').value;
        const gross = hundredths(product?.dataset.price) * BigInt(/^\d+$/.test(quantity) ? quantity : 0);
        const percentage = hundredths(row.querySelector('[name=percentage]').value);
        const flat = hundredths(row.querySelector('[name=flatDiscount]').value);
        const discount = (gross * percentage + 5000n) / 10000n + flat;
        const taxable = discount <= gross ? gross - discount : 0n;
        const gst = (taxable * hundredths(product?.dataset.gst) + 5000n) / 10000n;
        const cgst = intra ? (gst + 1n) / 2n : 0n;
        totals.subtotal += taxable;
        totals.cgst += cgst;
        totals.sgst += intra ? gst - cgst : 0n;
        totals.igst += intra ? 0n : gst;
        totals.total += taxable + gst;
        row.querySelector('output').textContent = money(taxable + gst);
        row.querySelector('.remove').disabled = lines.children.length === 1;
    }
    const rounded = (totals.total + 50n) / 100n * 100n;
    totals.roundOff = rounded - totals.total;
    totals.total = rounded;
    for (const [key, amount] of Object.entries(totals)) {
        document.getElementById(key).textContent = money(amount);
    }
}

document.querySelector('#add-line').addEventListener('click', () => {
    const row = blankLine.cloneNode(true);
    lines.append(row);
    row.querySelector('select').focus();
    refresh();
});
lines.addEventListener('click', event => {
    if (event.target.matches('.remove') && lines.children.length > 1) {
        event.target.closest('.line').remove();
        refresh();
    }
});
builder.addEventListener('input', refresh);
refresh();
