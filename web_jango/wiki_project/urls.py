from wiki_app import views
from django.contrib import admin
from django.urls import path, include
from django.conf import settings
from django.conf.urls.static import static
from rest_framework_simplejwt.views import TokenObtainPairView, TokenRefreshView
urlpatterns=[
 path('',views.article_list_page,name='home'),
 path('article/<int:pk>/',views.article_detail_page,name='article_detail'),
 path('article/new/',views.create_article_page,name='article_create'),
 path('article/<int:pk>/like/',views.like_article_page,name='article_like'),
 path('login/',views.login_page,name='login'), path('register/',views.register_page,name='register'),
 path('logout/',views.logout_page,name='logout'),
 path('admin/',admin.site.urls), path('api/',include('wiki_app.urls')),
 path('api/token/',TokenObtainPairView.as_view(),name='token_obtain_pair'),
 path('api/token/refresh/',TokenRefreshView.as_view(),name='token_refresh'),
 path('api-auth/',include('rest_framework.urls')),
]+static(settings.MEDIA_URL,document_root=settings.MEDIA_ROOT)
