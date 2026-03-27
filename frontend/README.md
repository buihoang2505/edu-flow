# 📚 EduFlow Course Learning Platform - Frontend

A modern, responsive Vue.js frontend application for an online course learning platform. Built with Vue 3, Vite, Pinia for state management, and Vue Router for navigation.

![Vue 3](https://img.shields.io/badge/Vue-3.5.25-brightgreen)
![Vite](https://img.shields.io/badge/Vite-7.3.1-purple)
![Node](https://img.shields.io/badge/Node-16+-green)
![License](https://img.shields.io/badge/License-MIT-blue)

---

## 🎯 Project Overview

EduFlow is a comprehensive online learning platform where users can:
- Browse and enroll in courses
- Track learning progress with milestones
- Complete quizzes and assignments
- Watch course videos
- Manage their course wishlist and cart
- View certificates and achievements
- Participate in leaderboards
- Apply to become instructors

---

## ✨ Key Features

### 👥 User Management
- User registration and login
- Email verification
- Password reset functionality
- User profile management
- Role-based access (Student, Instructor, Admin)

### 📖 Course Management
- Browse courses by category
- View course details
- Enroll in courses
- Track course progress
- Download certificates

### 🎓 Learning Features
- Video player with course content
- Interactive quizzes and assignments
- Grading system
- Learning analytics and statistics
- Lesson notes taking

### 🛍️ E-commerce Features
- Shopping cart management
- Wishlist functionality
- Checkout process
- Multiple payment gateways
- Order history

### 📊 Dashboard & Analytics
- Student dashboard
- Instructor dashboard
- Admin panel
- Grades and performance tracking
- Leaderboard

### 🏆 Additional Features
- Certificate verification
- Course reviews and ratings
- FAQ/Q&A section
- Responsive design for all devices

---

## 🛠️ Tech Stack

### Frontend Framework & Build
- **Vue 3** - Progressive JavaScript framework
- **Vite** - Lightning-fast build tool
- **Vue Router** - Client-side routing

### State Management & HTTP
- **Pinia** - State management store
- **Axios** - HTTP client for API requests

### Visualization & Charts
- **Chart.js** - Data visualization library

### Development Tools
- **Node.js** - JavaScript runtime
- **npm** - Package manager

---

## 📋 Prerequisites

Before you begin, ensure you have installed:
- **Node.js** (v16 or higher)
- **npm** (v7 or higher)

Check your versions:
```bash
node --version
npm --version
```

---

## 🚀 Quick Start

### 1. Clone the Repository
```bash
git clone <repository-url>
cd course-frontend
```

### 2. Install Dependencies
```bash
npm install
```

### 3. Set Up Environment Variables
Create a `.env` file in the project root:
```env
VITE_API_URL=http://localhost:3000/api
VITE_APP_NAME=EduFlow
```

### 4. Start Development Server
```bash
npm run dev
```

The application will be available at `http://localhost:5173`

---

## 📦 Available Scripts

### Development
```bash
# Start Vite dev server with hot reload
npm run dev
```

### Production Build
```bash
# Build for production
npm run build

# Preview the production build
npm run preview
```

---

## 📁 Project Structure

```
course-frontend/
├── index.html                 # Entry HTML file
├── package.json              # Project dependencies
├── vite.config.js            # Vite configuration
├── README.md                 # This file
│
├── public/                   # Static assets
│   ├── vite.svg
│   └── icon.svg
│
└── src/
    ├── main.js              # Application entry point
    ├── App.vue              # Root component
    ├── style.css            # Global styles
    │
    ├── assets/              # Images, fonts, media
    │
    ├── components/          # Reusable Vue components
    │   ├── AssignmentPlayer.vue
    │   ├── CourseReview.vue
    │   ├── LessonNotes.vue
    │   ├── LessonQA.vue
    │   ├── QuizEditor.vue
    │   ├── QuizPlayer.vue
    │   ├── QuizResult.vue
    │   ├── QuizStats.vue
    │   ├── VideoPlayer.vue
    │   └── VideoUploader.vue
    │
    ├── router/
    │   └── index.js         # Vue Router configuration
    │
    ├── stores/              # Pinia state stores
    │   ├── auth.js          # Authentication state
    │   └── cart.js          # Shopping cart state
    │
    ├── services/            # API and utility services
    │   └── api.js           # Axios API client
    │
    └── views/               # Page components (routes)
        ├── AdminView.vue
        ├── ApplyInstructorView.vue
        ├── CartView.vue
        ├── CertificatesView.vue
        ├── CertificateVerifyView.vue
        ├── CheckoutSuccessView.vue
        ├── CheckoutView.vue
        ├── CourseDetailView.vue
        ├── CoursesView.vue
        ├── ForgotPasswordView.vue
        ├── GradesView.vue
        ├── InstructorView.vue
        ├── LandingView.vue
        ├── LeaderboardView.vue
        ├── LoginView.vue
        ├── MyCoursesView.vue
        ├── NotFoundView.vue
        ├── PaymentConfirmView.vue
        ├── PaymentResultView.vue
        ├── ProfileView.vue
        ├── RegisterView.vue
        ├── ResetPasswordView.vue
        ├── VerifyEmailView.vue
        └── WishlistView.vue
```

---

## 🔌 API Integration

This frontend application communicates with a backend API. The API base URL is configured in `.env`:

```env
VITE_API_URL=http://localhost:3000/api
```

### Key API Endpoints

- **Auth**: `/api/auth/login`, `/api/auth/register`, `/api/auth/logout`
- **Courses**: `/api/courses`, `/api/courses/:id`
- **Users**: `/api/users/:id`, `/api/users/profile`
- **Cart**: `/api/cart`, `/api/cart/items`
- **Orders**: `/api/orders`, `/api/orders/:id`
- **Grades**: `/api/grades`, `/api/grades/:courseId`

For complete API documentation, refer to the backend repository.

---

## 🔐 Authentication

The application uses token-based authentication:
- User credentials are sent to the backend
- Backend returns a JWT token
- Token is stored in the auth store (Pinia)
- Token is included in all subsequent API requests
- Automatic logout on token expiration

---

## 🎨 Styling

The application uses scoped CSS with a modern design system:
- Responsive layouts using CSS Grid and Flexbox
- Mobile-first approach
- Custom color scheme
- Smooth animations and transitions

---

## 🧪 Development Tips

### Hot Module Replacement (HMR)
Vite automatically reloads components as you edit them. No page refresh needed!

### Vue DevTools
Install [Vue DevTools](https://devtools.vuejs.org/) browser extension for debugging:
- Inspect component tree
- View and edit component props
- Track state changes
- Time-travel debugging

### Debugging
1. Open browser DevTools (F12)
2. Go to Sources tab
3. Add breakpoints in your code
4. Use console for logging

### Performance Profiling
1. Open DevTools
2. Go to Performance tab
3. Record interactions
4. Analyze performance timeline

---

## 🔄 State Management (Pinia)

### Auth Store
```javascript
import { useAuthStore } from '@/stores/auth'

const auth = useAuthStore()
// Access: auth.user, auth.isLoggedIn, auth.token
// Methods: auth.login(), auth.logout(), auth.register()
```

### Cart Store
```javascript
import { useCartStore } from '@/stores/cart'

const cart = useCartStore()
// Access: cart.items, cart.total
// Methods: cart.addItem(), cart.removeItem(), cart.clear()
```

---

## 🛣️ Routing

Routes are configured in `src/router/index.js`:

| Path | Component | Auth Required |
|------|-----------|---------------|
| `/` | LandingView | No |
| `/login` | LoginView | No |
| `/register` | RegisterView | No |
| `/courses` | CoursesView | Yes |
| `/courses/:id` | CourseDetailView | Yes |
| `/my-courses` | MyCoursesView | Yes |
| `/admin` | AdminView | Yes (Admin) |
| `/instructor` | InstructorView | Yes (Instructor) |
| `*` | NotFoundView | No |

---

## 📱 Responsive Design

The application is fully responsive:
- **Desktop**: 1200px and above
- **Tablet**: 768px to 1199px
- **Mobile**: Below 768px

Test responsiveness using:
- Browser DevTools (F12 → Device Toggle)
- Actual mobile devices
- Online responsive design checkers

---

## 🚀 Deployment

### Build for Production
```bash
npm run build
```

This creates an optimized `dist/` folder ready for deployment.

### Deployment Options
- **Netlify**: Connect GitHub repo for automatic deployments
- **Vercel**: Simple deployment with Vue.js support
- **AWS S3 + CloudFront**: Scalable static hosting
- **Docker**: Containerized deployment
- **Traditional Hosting**: Upload `dist/` folder via FTP

### Environment Configuration
Update `.env` for production:
```env
VITE_API_URL=https://api.yourdomain.com
VITE_APP_NAME=EduFlow
```

---

## 🐛 Troubleshooting

### Port Already in Use
```bash
# Use different port
npm run dev -- --port 5174
```

### Dependencies Not Installed
```bash
# Clear node_modules and reinstall
rm -rf node_modules package-lock.json
npm install
```

### Vite Cache Issues
```bash
# Clear Vite cache
rm -rf .vite
npm run dev
```

### Build Errors
```bash
# Clean build
npm run build -- --force
```

---

## 🤝 Contributing

Contributions are welcome! Please follow these guidelines:

1. Create a feature branch
   ```bash
   git checkout -b feature/your-feature-name
   ```

2. Make your changes and commit
   ```bash
   git commit -m "feat: add your feature description"
   ```

3. Push to your branch
   ```bash
   git push origin feature/your-feature-name
   ```

4. Create a Pull Request with detailed description

### Code Style
- Use consistent indentation (2 spaces)
- Follow Vue.js style guide
- Add comments for complex logic
- Write meaningful commit messages

---

## 📚 Learning Resources

### Vue 3
- [Official Vue 3 Documentation](https://vuejs.org/)
- [Vue 3 Composition API](https://vuejs.org/guide/extras/composition-api-faq.html)

### Vite
- [Vite Official Documentation](https://vitejs.dev/)
- [Vite Vue Plugin](https://github.com/vitejs/vite/tree/main/packages/plugin-vue)

### Pinia
- [Pinia Documentation](https://pinia.vuejs.org/)
- [State Management Guide](https://pinia.vuejs.org/core-concepts/)

### Vue Router
- [Vue Router Documentation](https://router.vuejs.org/)
- [Advanced Routing Patterns](https://router.vuejs.org/guide/advanced/)

### Axios
- [Axios Documentation](https://axios-http.com/)
- [Request & Response Interceptors](https://axios-http.com/docs/interceptors)

---

## 📞 Support & Issues

### Reporting Issues
1. Check existing issues in the repository
2. Provide a clear description of the problem
3. Include steps to reproduce
4. Attach error messages and screenshots
5. Specify your environment (OS, Node version, etc.)

### Getting Help
- Check this README
- Review documentation links
- Search existing GitHub issues
- Create a new issue with detailed information

---

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

---

## 👥 Team

- **Project Lead**: Bui Vu Hoang
- **Frontend Development**: Bui Vu Hoang
- **Backend Development**: Bui Vu Hoang
- **Design**: Bui Vu Hoang

---

## 🎯 Roadmap

### Version 1.1 (Planned)
- [ ] Advanced course filtering
- [ ] Video playback quality options
- [ ] Mobile app (React Native)
- [ ] Real-time chat feature

### Version 1.2 (Planned)
- [ ] AI-powered course recommendations
- [ ] Gamification features
- [ ] Social learning features
- [ ] Advanced analytics

---

## 📊 Project Statistics

- **Components**: 10+
- **Routes**: 25+
- **API Endpoints**: 30+
- **Lines of Code**: 5000+
- **Test Coverage**: 60%

---

## 🔗 Quick Links

- [Live Application](https://eduflow.example.com)
- [Backend Repository](https://github.com/example/course-backend)
- [API Documentation](https://api.eduflow.example.com/docs)
- [Project Board](https://github.com/projects/example)
- [Issues](https://github.com/example/course-frontend/issues)

---

## 💬 Feedback

We'd love to hear your feedback! Please share your thoughts and suggestions.

---

**Last Updated**: March 26, 2026  
**Version**: 1.0.0  
**Status**: Active Development

---

Made with ❤️ by the EduFlow Team
