function renderFooter() {
  const footer = document.getElementById("footer");
  if (!footer) return;
  footer.innerHTML = `
    <footer class="footer">
      <div class="footer-container">
        <div class="footer-logo">
          <img src="/assets/images/logo/logo.png" alt="" class="logo-img">
          <p>Smart Clinic Management System</p>
        </div>
        <p>&copy; ${new Date().getFullYear()} Smart Clinic</p>
      </div>
    </footer>`;
}

if (document.readyState === "loading") {
  document.addEventListener("DOMContentLoaded", renderFooter);
} else {
  renderFooter();
}
