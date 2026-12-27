using System.Net.Http.Headers;
using System.Text;
using System.Text.Json;
using System.Text.Json.Serialization;

namespace WikiAdmin;

public partial class Form1 : Form
{
    private readonly HttpClient _http = new() { BaseAddress = new Uri("http://127.0.0.1:8000/") };
    private string? _accessToken;
    private readonly DataGridView _grid = new();
    private readonly Label _status = new();
    private readonly TextBox _username = new() { Text = "admin" };
    private readonly TextBox _password = new() { UseSystemPasswordChar = true };
    private readonly Panel _loginPanel = new();
    private readonly Panel _dashboardPanel = new();

    public Form1()
    {
        InitializeComponent();
        Text = "ATLAS WIKI · Центр модерации";
        StartPosition = FormStartPosition.CenterScreen;
        MinimumSize = new Size(920, 600);
        Size = new Size(1180, 760);
        BackColor = Color.FromArgb(245, 247, 251);
        BuildLogin(); BuildDashboard(); ShowLogin();
    }

    private void BuildLogin()
    {
        _loginPanel.Dock = DockStyle.Fill; _loginPanel.BackColor = Color.FromArgb(17, 29, 49);
        var card = new Panel { Size = new Size(410, 390), BackColor = Color.White };
        card.Location = new Point((ClientSize.Width-card.Width)/2,(ClientSize.Height-card.Height)/2); card.Anchor=AnchorStyles.None;
        var brand=new Label{Text="A  ATLAS WIKI",Font=new Font("Segoe UI",13,FontStyle.Bold),ForeColor=Color.FromArgb(24,43,70),AutoSize=true,Location=new Point(38,35)};
        var title=new Label{Text="Вход модератора",Font=new Font("Segoe UI",21,FontStyle.Bold),ForeColor=Color.FromArgb(24,38,60),AutoSize=true,Location=new Point(38,92)};
        var hint=new Label{Text="Используйте учётную запись администратора Wiki",Font=new Font("Segoe UI",9),ForeColor=Color.Gray,AutoSize=true,Location=new Point(40,135)};
        var userLabel=new Label{Text="ЛОГИН",Font=new Font("Segoe UI",8,FontStyle.Bold),ForeColor=Color.Gray,AutoSize=true,Location=new Point(40,185)};
        _username.SetBounds(40,207,330,38); _username.Font=new Font("Segoe UI",11);
        var passLabel=new Label{Text="ПАРОЛЬ",Font=new Font("Segoe UI",8,FontStyle.Bold),ForeColor=Color.Gray,AutoSize=true,Location=new Point(40,258)};
        _password.SetBounds(40,280,330,38); _password.Font=new Font("Segoe UI",11);
        var login=MakeButton("Войти в систему",Color.FromArgb(39,100,216),Color.White); login.SetBounds(40,335,330,38); login.Click+=async(_,_)=>await LoginAsync();
        card.Controls.AddRange(new Control[]{brand,title,hint,userLabel,_username,passLabel,_password,login}); _loginPanel.Controls.Add(card); Controls.Add(_loginPanel);
        Resize+=(_,_)=>card.Location=new Point(Math.Max(0,(ClientSize.Width-card.Width)/2),Math.Max(0,(ClientSize.Height-card.Height)/2));
        _password.KeyDown+=async(_,e)=>{if(e.KeyCode==Keys.Enter){e.SuppressKeyPress=true;await LoginAsync();}};
    }

    private void BuildDashboard()
    {
        _dashboardPanel.Dock=DockStyle.Fill;
        var header=new Panel{Dock=DockStyle.Top,Height=76,BackColor=Color.FromArgb(17,29,49),Padding=new Padding(25,0,25,0)};
        var title=new Label{Text="ATLAS WIKI   /   МОДЕРАЦИЯ",AutoSize=true,ForeColor=Color.White,Font=new Font("Segoe UI",14,FontStyle.Bold),Location=new Point(25,24)};
        var logout=MakeButton("Выйти",Color.FromArgb(38,54,78),Color.White);logout.Size=new Size(100,34);logout.Anchor=AnchorStyles.Top|AnchorStyles.Right;logout.Location=new Point(Width-150,20);logout.Click+=(_,_)=>{_accessToken=null;_http.DefaultRequestHeaders.Authorization=null;ShowLogin();};
        header.Controls.Add(title);header.Controls.Add(logout);header.Resize+=(_,_)=>logout.Left=header.ClientSize.Width-logout.Width-25;
        var toolbar=new FlowLayoutPanel{Dock=DockStyle.Top,Height=68,Padding=new Padding(22,14,22,8),BackColor=Color.White,WrapContents=false};
        var refresh=MakeButton("↻  Обновить",Color.FromArgb(235,241,250),Color.FromArgb(40,75,125));
        var approve=MakeButton("✓  Одобрить",Color.FromArgb(30,145,105),Color.White);
        var reject=MakeButton("×  Отклонить",Color.FromArgb(191,73,83),Color.White);
        var delete=MakeButton("Удалить",Color.FromArgb(245,235,237),Color.FromArgb(170,55,70));
        refresh.Click+=async(_,_)=>await LoadArticlesAsync();approve.Click+=async(_,_)=>await ChangeStatusAsync("approved");reject.Click+=async(_,_)=>await ChangeStatusAsync("rejected");delete.Click+=async(_,_)=>await DeleteArticleAsync();
        toolbar.Controls.AddRange(new Control[]{refresh,approve,reject,delete});
        _grid.Dock=DockStyle.Fill;_grid.BackgroundColor=Color.White;_grid.BorderStyle=BorderStyle.None;_grid.ReadOnly=true;_grid.AllowUserToAddRows=false;_grid.AllowUserToDeleteRows=false;_grid.SelectionMode=DataGridViewSelectionMode.FullRowSelect;_grid.MultiSelect=false;_grid.AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill;_grid.RowHeadersVisible=false;_grid.EnableHeadersVisualStyles=false;_grid.ColumnHeadersDefaultCellStyle.BackColor=Color.FromArgb(238,242,248);_grid.ColumnHeadersDefaultCellStyle.ForeColor=Color.FromArgb(65,80,105);_grid.ColumnHeadersDefaultCellStyle.Font=new Font("Segoe UI",9,FontStyle.Bold);_grid.DefaultCellStyle.Font=new Font("Segoe UI",9);_grid.DefaultCellStyle.SelectionBackColor=Color.FromArgb(222,234,255);_grid.DefaultCellStyle.SelectionForeColor=Color.FromArgb(25,45,75);_grid.RowTemplate.Height=38;
        _grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="Id",HeaderText="ID",FillWeight=35});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="Title",HeaderText="Заголовок",FillWeight=210});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="AuthorName",HeaderText="Автор",FillWeight=85});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="StatusLabel",HeaderText="Статус",FillWeight=75});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="LikesCount",HeaderText="Лайки",FillWeight=45});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="CommentsCount",HeaderText="Комментарии",FillWeight=75});_grid.Columns.Add(new DataGridViewTextBoxColumn{DataPropertyName="CreatedAt",HeaderText="Создано",FillWeight=90});
        _status.Text="Подключение к локальному серверу: 127.0.0.1:8000";_status.Dock=DockStyle.Bottom;_status.Height=34;_status.Padding=new Padding(22,8,0,0);_status.ForeColor=Color.FromArgb(115,128,150);_status.Font=new Font("Segoe UI",8);
        _dashboardPanel.Controls.Add(_grid);_dashboardPanel.Controls.Add(_status);_dashboardPanel.Controls.Add(toolbar);_dashboardPanel.Controls.Add(header);Controls.Add(_dashboardPanel);
    }

    private static Button MakeButton(string text,Color back,Color fore)=>new(){Text=text,AutoSize=true,Height=36,FlatStyle=FlatStyle.Flat,BackColor=back,ForeColor=fore,Font=new Font("Segoe UI",9,FontStyle.Bold),Padding=new Padding(12,0,12,0),Margin=new Padding(0,0,10,0),Cursor=Cursors.Hand};
    private void ShowLogin(){_dashboardPanel.Visible=false;_loginPanel.Visible=true;_loginPanel.BringToFront();}
    private void ShowDashboard(){_loginPanel.Visible=false;_dashboardPanel.Visible=true;_dashboardPanel.BringToFront();}

    private async Task LoginAsync()
    {
        try{using var response=await _http.PostAsync("api/token/",new StringContent(JsonSerializer.Serialize(new{username=_username.Text.Trim(),password=_password.Text}),Encoding.UTF8,"application/json"));if(!response.IsSuccessStatusCode){MessageBox.Show("Неверный логин или пароль.","Вход не выполнен",MessageBoxButtons.OK,MessageBoxIcon.Warning);return;}using var doc=JsonDocument.Parse(await response.Content.ReadAsStringAsync());_accessToken=doc.RootElement.GetProperty("access").GetString();_http.DefaultRequestHeaders.Authorization=new AuthenticationHeaderValue("Bearer",_accessToken);ShowDashboard();await LoadArticlesAsync();}
        catch(Exception ex){MessageBox.Show($"Не удалось подключиться к API. Запустите Django на 127.0.0.1:8000.\n\n{ex.Message}","Ошибка подключения",MessageBoxButtons.OK,MessageBoxIcon.Error);}
    }
    private async Task LoadArticlesAsync()
    {
        try{using var response=await _http.GetAsync("api/articles/?moderation=1");response.EnsureSuccessStatusCode();using var doc=JsonDocument.Parse(await response.Content.ReadAsStringAsync());var rows=doc.RootElement.TryGetProperty("results",out var results)?results:doc.RootElement;var items=JsonSerializer.Deserialize<List<ArticleDto>>(rows.GetRawText(),new JsonSerializerOptions{PropertyNameCaseInsensitive=true})??new();_grid.DataSource=items;_status.Text=$"Загружено статей: {items.Count}     ·     Сервер: подключён";}
        catch(Exception ex){_status.Text="Ошибка загрузки: "+ex.Message;}
    }
    private ArticleDto? SelectedArticle()=>_grid.CurrentRow?.DataBoundItem as ArticleDto;
    private async Task ChangeStatusAsync(string status)
    {
        var item=SelectedArticle();if(item==null){MessageBox.Show("Выберите статью в таблице.");return;}try{using var response=await _http.PatchAsync($"api/articles/{item.Id}/?moderation=1",new StringContent(JsonSerializer.Serialize(new{status}),Encoding.UTF8,"application/json"));if(!response.IsSuccessStatusCode){MessageBox.Show("Не удалось изменить статус. Проверьте права администратора.");return;}await LoadArticlesAsync();}catch(Exception ex){MessageBox.Show(ex.Message,"Ошибка");}
    }
    private async Task DeleteArticleAsync()
    {
        var item=SelectedArticle();if(item==null){MessageBox.Show("Выберите статью в таблице.");return;}if(MessageBox.Show($"Удалить статью «{item.Title}»?","Подтверждение",MessageBoxButtons.YesNo,MessageBoxIcon.Warning)!=DialogResult.Yes)return;try{using var response=await _http.DeleteAsync($"api/articles/{item.Id}/?moderation=1");if(!response.IsSuccessStatusCode){MessageBox.Show("Удаление не выполнено. Проверьте права администратора.");return;}await LoadArticlesAsync();}catch(Exception ex){MessageBox.Show(ex.Message,"Ошибка");}
    }
    private sealed class ArticleDto
    {
        [JsonPropertyName("id")]public int Id{get;set;}[JsonPropertyName("title")]public string Title{get;set;}="";[JsonPropertyName("author_name")]public string AuthorName{get;set;}="";[JsonPropertyName("status")]public string Status{get;set;}="";[JsonIgnore]public string StatusLabel=>Status switch{"approved"=>"Одобрено","pending"=>"На проверке","rejected"=>"Отклонено","draft"=>"Черновик",_=>Status};[JsonPropertyName("likes_count")]public int LikesCount{get;set;}[JsonPropertyName("comments_count")]public int CommentsCount{get;set;}[JsonPropertyName("created_at")]public string CreatedAt{get;set;}="";
    }
}
