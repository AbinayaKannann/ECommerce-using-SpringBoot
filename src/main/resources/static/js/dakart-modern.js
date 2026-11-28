document.addEventListener('DOMContentLoaded', () => {
  // Sticky navbar glass elevation on scroll
  const navbar = document.querySelector('.dk-navbar');
  if (navbar) {
    window.addEventListener('scroll', () => {
      navbar.classList.toggle('scrolled', window.scrollY > 12);
    });
  }

  // Liquid Glass specular cursor-tracking highlight on cards
  document.querySelectorAll('.dk-product-card, .dk-card').forEach(card => {
    card.addEventListener('mousemove', (e) => {
      const rect = card.getBoundingClientRect();
      const x = ((e.clientX - rect.left) / rect.width) * 100;
      const y = ((e.clientY - rect.top) / rect.height) * 100;
      card.style.setProperty('--mx', x.toFixed(1) + '%');
      card.style.setProperty('--my', y.toFixed(1) + '%');
    });
  });

  // Live search autocomplete
  const searchInput = document.getElementById('dkSearchInput');
  const searchDropdown = document.getElementById('dkSearchDropdown');
  let searchTimer = null;

  if (searchInput && searchDropdown) {
    searchInput.addEventListener('input', () => {
      const q = searchInput.value.trim();
      clearTimeout(searchTimer);
      if (q.length < 2) {
        searchDropdown.style.display = 'none';
        searchDropdown.innerHTML = '';
        return;
      }
      searchTimer = setTimeout(async () => {
        try {
          const res = await fetch('/api/search/suggest?keyword=' + encodeURIComponent(q));
          const items = await res.json();
          if (!items || items.length === 0) {
            searchDropdown.innerHTML = '<div class="p-3 text-muted small">No matching products found</div>';
          } else {
            searchDropdown.innerHTML = items.map(item => `
              <a href="${item.url}" class="dk-search-item">
                <img src="${item.image}" alt="${escapeHtml(item.name)}">
                <div class="flex-grow-1">
                  <div class="fw-semibold small">${escapeHtml(item.name)}</div>
                  <div class="text-muted" style="font-size:0.75rem">${escapeHtml(item.category)}</div>
                </div>
                <div class="fw-bold text-primary">$${item.price}</div>
              </a>
            `).join('');
          }
          searchDropdown.style.display = 'block';
        } catch (e) {
          searchDropdown.style.display = 'none';
        }
      }, 220);
    });

    document.addEventListener('click', (e) => {
      if (!searchInput.contains(e.target) && !searchDropdown.contains(e.target)) {
        searchDropdown.style.display = 'none';
      }
    });
  }

  // Product detail gallery switcher
  const thumbItems = document.querySelectorAll('.dk-thumb-item');
  const mainImg = document.getElementById('dkMainProductImg');
  if (thumbItems.length && mainImg) {
    thumbItems.forEach(item => {
      item.addEventListener('click', (e) => {
        e.preventDefault();
        const src = item.getAttribute('data-img');
        if (src) {
          mainImg.src = src;
          thumbItems.forEach(t => t.classList.remove('active'));
          item.classList.add('active');
        }
      });
    });
  }

  // Variation pill/swatch selectors synced with select/hidden input
  document.querySelectorAll('.dk-swatch-pill').forEach(btn => {
    btn.addEventListener('click', () => {
      const targetId = btn.getAttribute('data-target');
      const val = btn.getAttribute('data-value');
      const group = btn.closest('.dk-swatch-group');
      if (group) {
        group.querySelectorAll('.dk-swatch-pill').forEach(b => b.classList.remove('selected'));
      }
      btn.classList.add('selected');
      const input = document.getElementById(targetId);
      if (input) {
        input.value = val;
      }
    });
  });

  // Profile image live preview
  const profileFileInput = document.getElementById('profilePictureInput');
  const profilePreview = document.getElementById('profilePicturePreview');
  if (profileFileInput && profilePreview) {
    profileFileInput.addEventListener('change', (e) => {
      const file = e.target.files[0];
      if (file) {
        profilePreview.src = URL.createObjectURL(file);
      }
    });
  }

  // Quick View modal
  const qvModalEl = document.getElementById('dkQuickViewModal');
  if (qvModalEl && window.bootstrap) {
    const qvModal = new bootstrap.Modal(qvModalEl);
    document.querySelectorAll('.dk-quick-view-btn').forEach(btn => {
      btn.addEventListener('click', async (e) => {
        e.preventDefault();
        e.stopPropagation();
        const productId = btn.getAttribute('data-product-id');
        try {
          const res = await fetch('/api/products/' + productId);
          if (!res.ok) return;
          const p = await res.json();
          document.getElementById('qvImg').src = p.image;
          document.getElementById('qvCategory').textContent = p.category;
          document.getElementById('qvTitle').textContent = p.name;
          document.getElementById('qvPrice').textContent = '$ ' + p.price;
          document.getElementById('qvDesc').textContent = p.description || '';
          document.getElementById('qvDetailLink').href = p.url;
          document.getElementById('qvForm').action = '/cart/add_cart/' + p.id;

          const colorSelect = document.getElementById('qvColorSelect');
          const colorWrap = document.getElementById('qvColorWrap');
          if (p.colors && p.colors.length > 0) {
            colorWrap.style.display = 'block';
            colorSelect.required = true;
            colorSelect.innerHTML = '<option value="" disabled selected>Select Color</option>' +
              p.colors.map(c => `<option value="${escapeHtml(c.toLowerCase())}">${escapeHtml(capitalize(c))}</option>`).join('');
          } else {
            colorWrap.style.display = 'none';
            colorSelect.required = false;
            colorSelect.innerHTML = '';
          }

          const sizeSelect = document.getElementById('qvSizeSelect');
          const sizeWrap = document.getElementById('qvSizeWrap');
          if (p.sizes && p.sizes.length > 0) {
            sizeWrap.style.display = 'block';
            sizeSelect.required = true;
            sizeSelect.innerHTML = '<option value="" disabled selected>Select Size</option>' +
              p.sizes.map(s => `<option value="${escapeHtml(s.toLowerCase())}">${escapeHtml(capitalize(s))}</option>`).join('');
          } else {
            sizeWrap.style.display = 'none';
            sizeSelect.required = false;
            sizeSelect.innerHTML = '';
          }

          const addBtn = document.getElementById('qvSubmitBtn');
          if (p.stock <= 0) {
            addBtn.disabled = true;
            addBtn.textContent = 'Out of Stock';
          } else {
            addBtn.disabled = false;
            addBtn.innerHTML = '<i class="fa-solid fa-cart-plus me-2"></i>Add to Cart';
          }

          qvModal.show();
        } catch (err) {
          console.error(err);
        }
      });
    });
  }
});

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function capitalize(str) {
  if (!str) return '';
  return str.charAt(0).toUpperCase() + str.slice(1);
}
