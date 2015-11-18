# Bitbucket References Plugin for IntelliJ Platform #

This is a plugin for [IntelliJ IDEA Platform](https://www.jetbrains.com/idea/plugins/) that adds following actions for projects hosted on Bitbucket or Stash:

* copy Bitbucket/Stash link to the selected file or selected lines in the file
* open selected file or selected lines in the file in Bitbucket/Stash in your Browser
* open selected commit in Bitbucket/Stash in your Browser

Plugin uses project's VCS settings (supports both Git and Mercurial) to build links to the Bitbucket/Stash repository.


## Development

To build the plugin you will need:

* [set up IntelliJ Platform SDK](http://www.jetbrains.org/intellij/sdk/docs/basics/getting_started/setting_up_environment.html)
* add `git4idea` and `hg4idea` plugin jars to the classpath of IntelliJ Platform SDK (plugins are in `IDEA_HOME/plugins` directory)
* create new IDEA project of type `IntelliJ Platform Plugin`
* point it to the directory containing this file
* once the project is opened, mark src directory as `Sources Root`, `test` as `Test Sources Root` and `resources`
  as `Resources Root`
* go to `File -> Project Structure`, select

To run unit tests you will need Mockito library, to set it up:

* go to `File -> Project Structure`, select `Project Settings -> Libraries`
* press `+` above the (empty) list, select `From Maven...`
* a dialog will appear -- search for `org.mockito:mockito-all:1.10.19`
* enable `Download to` checkbox, by default it downloads jar to `/lib` subdirectory which is already in `.gitignore`
* confirm by clicking `Ok` button
* accept adding library to the plugin module
* go to `Project Settings -> Modules`, then open `Dependencies` tab on the right pane
* change Scope for Mockito library to `Test`

To run the plugin:

* go to `Run -> Edit configurations...`
* add new `Plugin` configuration and give it desired name